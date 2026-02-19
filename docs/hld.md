# Map Platform — High-Level Design (HLD)

**Version:** 1.0  
**Status:** Draft  
**Classification:** Architecture Design Document  
**Traceability:** req.md  
**Last Updated:** February 2025

---

## Executive Summary

This High-Level Design (HLD) document defines the **architecture** for a world-class map and navigation platform. It translates the requirements in `req.md` into a concrete, scalable, and resilient system design using industry-standard patterns: microservices, event-driven architecture, geo-distributed deployment, and layered caching.

**Design Principles:**
- **Decouple for scale** — Independent services with clear boundaries; each scales to its own demand curve.
- **Edge-first** — Push static and semi-static data (tiles, styles) to the edge; minimize origin load.
- **Real-time by design** — Traffic and incidents flow through streaming pipelines; routing consumes live weights.
- **Fail gracefully** — Every service has fallbacks; the map never goes dark.
- **Observable by default** — Traces, metrics, logs at every layer; SLO-driven operations.

---

## 1. Document Structure

This HLD follows the **C4 model** for software architecture visualization:

| Level | Diagram | Purpose |
|-------|---------|---------|
| 1 | System Context | Who uses the system; external dependencies |
| 2 | Container | Major subsystems and data stores |
| 3 | Component | Internal structure of key containers |
| — | Deployment | Multi-region topology |
| — | Data Flow | Critical request paths |
| — | Technology Choices | Rationale and alternatives |

---

## 2. System Context (C4 Level 1)

### 2.1 Context Diagram

```
                                    ┌──────────────────────────────────────────┐
                                    │           EXTERNAL ACTORS                 │
                                    └──────────────────────────────────────────┘
                                                       │
      ┌─────────────┐    ┌─────────────┐    ┌─────────────┐    ┌─────────────┐
      │ Web Users   │    │ Mobile Apps │    │ API Keys    │    │  Partners   │
      │ (Browser)   │    │ (iOS/And.)  │    │ (Developers)│    │  (GTFS etc) │
      └──────┬──────┘    └──────┬──────┘    └──────┬──────┘    └──────┬──────┘
             │                  │                  │                  │
             └──────────────────┼──────────────────┼──────────────────┘
                                │                  │
                                ▼                  ▼
┌─────────────────────────────────────────────────────────────────────────────────┐
│                        MAP PLATFORM (Software System)                             │
│                                                                                  │
│   "Provides map display, geocoding, routing, navigation, and place search        │
│    at global scale with sub-second latency and 99.99% availability."             │
└─────────────────────────────────────────────────────────────────────────────────┘
                                │
                                │ uses
                                ▼
┌─────────────────────────────────────────────────────────────────────────────────┐
│                        EXTERNAL SYSTEMS                                           │
├─────────────────┬─────────────────┬─────────────────┬─────────────────┬───────────┤
│ OpenStreetMap   │ Satellite      │ Transit Feeds   │ Weather API     │ Identity  │
│ (Map Data)      │ Imagery (S3)   │ (GTFS/GTFS-RT)  │ (Optional)      │ Provider  │
└─────────────────┴─────────────────┴─────────────────┴─────────────────┴───────────┘
```

### 2.2 User Types and Primary Interactions

| Actor | Primary Use Case | Access Path |
|-------|------------------|-------------|
| Web User | Browse map, search, get directions | Web App (SPA) → API Gateway |
| Mobile User | Navigation, offline maps, voice guidance | Native SDK → API Gateway |
| Developer | Geocoding, routing, places API | API Key → REST/gRPC |
| Partner | Push transit data, incident feeds | Ingest API / Webhooks |
| Admin | Moderation, config, analytics | Admin Console → Internal APIs |

---

## 3. Container Diagram (C4 Level 2)

### 3.1 Container Overview

The Map Platform is decomposed into **11 containers** (applications/data stores) that can be deployed and scaled independently.

```
┌─────────────────────────────────────────────────────────────────────────────────────────────────┐
│                                    MAP PLATFORM                                                   │
├─────────────────────────────────────────────────────────────────────────────────────────────────┤
│                                                                                                 │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐          │
│  │   Web Client    │  │  Mobile Clients  │  │  API Gateway     │  │  WebSocket       │          │
│  │   (SPA)         │  │  (SDKs)         │  │                  │  │  Gateway        │          │
│  │                 │  │                 │  │  • Auth/Rate     │  │                 │          │
│  │  MapLibre/      │  │  MapLibre/Native│  │  • Routing       │  │  • Live ETA     │          │
│  │  Leaflet        │  │  Core           │  │  • Validation    │  │  • Location     │          │
│  └────────┬────────┘  └────────┬────────┘  └────────┬─────────┘  │  sharing        │          │
│           │                   │                    │            └────────┬─────────┘          │
│           └───────────────────┴────────────────────┼─────────────────────┘                    │
│                                                    │                                            │
│                                                    ▼                                            │
│  ┌─────────────────────────────────────────────────────────────────────────────────────────┐   │
│  │                              BACKEND SERVICES (Microservices)                             │   │
│  ├─────────────┬─────────────┬─────────────┬─────────────┬─────────────┬───────────────────┤   │
│  │ Tile        │ Geocoding  │ Routing     │ Places      │ Traffic     │ User & Offline     │   │
│  │ Service     │ Service     │ Service     │ Service     │ Service     │ Service            │   │
│  │             │             │             │             │             │                    │   │
│  │ • Vector    │ • Forward   │ • CH/MLD    │ • POI       │ • Incidents │ • Saved places     │   │
│  │ • Raster    │ • Reverse   │ • Multi-mode│ • Search    │ • Flow      │ • Offline packs    │   │
│  │ • Styles    │ • Auto      │ • Transit   │ • Reviews   │ • Predict   │ • Location share   │   │
│  └──────┬──────┴──────┬──────┴──────┬──────┴──────┬──────┴──────┬──────┴────────┬───────────┘   │
│         │             │            │             │             │                │               │
│         ▼             ▼            ▼             ▼             ▼                ▼               │
│  ┌─────────────────────────────────────────────────────────────────────────────────────────┐   │
│  │                              DATA LAYER                                                   │   │
│  ├─────────────┬─────────────┬─────────────┬─────────────┬─────────────┬───────────────────┤   │
│  │ Object      │ PostGIS     │ Redis       │ Elasticsearch│ Kafka       │ Message Queue     │   │
│  │ Store       │ (Road Graph)│ (Cache)     │ (Search)    │ (Streams)   │ (Async Jobs)      │   │
│  │ (Tiles)     │             │             │             │             │                   │   │
│  └─────────────┴─────────────┴─────────────┴─────────────┴─────────────┴───────────────────┘   │
│                                                                                                 │
│  ┌─────────────────────────────────────────────────────────────────────────────────────────┐   │
│  │                              INGESTION PIPELINE                                            │   │
│  │  OSM PBF → Extract → Validate → Transform → Load → PostGIS / Object Store / ES           │   │
│  │  GTFS → Parse → Validate → Load → Transit DB                                              │   │
│  │  Probes/Incidents → Kafka → Traffic Service → Routing Weights                             │   │
│  └─────────────────────────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────────────────────────┘
```

### 3.2 Container Descriptions

| Container | Responsibility | Key Interfaces | Scaling |
|-----------|----------------|---------------|---------|
| **Web Client** | Map UX in browser; tile fetch; search UI | CDN, API Gateway | Static (CDN) |
| **Mobile Clients** | Native map, offline, voice; SDK | CDN, API, WebSocket | N/A (client) |
| **API Gateway** | Auth, rate limit, routing, validation | All backend services | Horizontal |
| **WebSocket Gateway** | Live ETA, location sharing, push | Traffic, User Service | Horizontal |
| **Tile Service** | Serve vector/raster tiles; style assembly | Object Store, CDN | Read-through cache |
| **Geocoding Service** | Forward/reverse geocode; autocomplete | PostGIS, Elasticsearch, Redis | Horizontal |
| **Routing Service** | Compute routes; CH/MLD; traffic-aware | PostGIS (graph), Redis, Traffic | Horizontal |
| **Places Service** | POI search; place details; reviews | Elasticsearch, PostGIS, Redis | Horizontal |
| **Traffic Service** | Incidents; flow; predictions; consumption | Kafka, Redis, PostGIS | Horizontal |
| **User & Offline Service** | Saved places; offline packs; sharing | PostGIS, Object Store, Redis | Horizontal |
| **Object Store** | Tiles, offline packs, imagery | — | Managed (S3/GCS) |
| **PostGIS** | Road graph; admin boundaries; geometries | — | Sharded + replicas |
| **Redis** | Cache; rate limits; session; pub/sub | — | Cluster |
| **Elasticsearch** | Full-text search; POI; addresses | — | Cluster |
| **Kafka** | Real-time events; traffic; incidents | — | Cluster |
| **Message Queue** | Async jobs; offline pack generation | — | Managed (SQS/RabbitMQ) |

---

## 4. Component Diagrams (C4 Level 3)

### 4.1 API Gateway (Component View)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           API GATEWAY                                         │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│  │ Ingress     │  │ Auth        │  │ Rate        │  │ Request     │         │
│  │ Controller  │→ │ Middleware  │→ │ Limiter     │→ │ Router      │         │
│  │             │  │ (API Key/   │  │ (Token      │  │ (Path-based)│         │
│  │ TLS, DDoS   │  │ JWT)        │  │ bucket)     │  │             │         │
│  └─────────────┘  └─────────────┘  └──────┬──────┘  └──────┬──────┘         │
│                                          │                 │                │
│                                          ▼                 ▼                │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────────────────────┐ │
│  │ Circuit     │  │ Response    │  │ Backend Service Proxies              │ │
│  │ Breaker     │  │ Cache       │  │ /v1/geocode, /v1/route, /v1/places…  │ │
│  │             │  │ (GET only)  │  │                                     │ │
│  └─────────────┘  └─────────────┘  └─────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────────────────┘
```

**Flow:** Request → Ingress → Auth → Rate Limit → Circuit Breaker → Router → Backend. Response may be served from cache for idempotent GETs.

### 4.2 Routing Service (Component View)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           ROUTING SERVICE                                    │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                        Route Request Handler                          │   │
│  │  • Parse origin, destination, mode, options                           │   │
│  │  • Validate & snap to graph                                           │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    │                                        │
│         ┌──────────────────────────┼──────────────────────────┐            │
│         ▼                          ▼                          ▼            │
│  ┌─────────────┐           ┌─────────────┐           ┌─────────────┐        │
│  │ Road Router │           │ Transit     │           │ Matrix      │        │
│  │             │           │ Router      │           │ Router      │        │
│  │ CH / MLD    │           │ (RAPTOR)    │           │ (Batch)     │        │
│  │ A* fallback │           │             │           │             │        │
│  └──────┬──────┘           └──────┬──────┘           └──────┬──────┘        │
│         │                         │                         │               │
│         └─────────────────────────┼─────────────────────────┘               │
│                                   ▼                                         │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                    Graph & Traffic Data Access                       │   │
│  │  • PostGIS: road graph, CH shortcuts (by region shard)              │   │
│  │  • Redis: traffic weights (edge speed multipliers)                   │   │
│  │  • Traffic Service: incident avoidance                              │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                    Maneuver & Geometry Builder                        │   │
│  │  • Turn instructions, lane hints, distance/duration per step          │   │
│  │  • Encoded polyline output                                            │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 4.3 Geocoding Service (Component View)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          GEOCODING SERVICE                                   │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌────────────┐ │
│  │ Query       │     │ Address     │     │ Spatial     │     │ Result     │ │
│  │ Parser      │ →   │ Normalizer  │ →   │ Resolver    │ →   │ Ranker     │ │
│  │             │     │             │     │             │     │            │ │
│  │ Tokenize,   │     │ Format per  │     │ ES +        │     │ Relevancy, │ │
│  │ Components  │     │ locale      │     │ PostGIS     │     │ proximity  │ │
│  └─────────────┘     └─────────────┘     └──────┬──────┘     └────────────┘ │
│                                                 │                            │
│                                                 ▼                            │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                    Data Access Layer                                  │   │
│  │  • Elasticsearch: full-text (addresses, POI names)                   │   │
│  │  • PostGIS: reverse geocode (lat/lng → address)                      │   │
│  │  • Redis: autocomplete prefix cache, geocode result cache            │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 4.4 Traffic Service (Component View)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          TRAFFIC SERVICE                                     │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌────────────┐ │
│  │ Kafka       │     │ Aggregation │     │ Incident    │     │ Traffic    │ │
│  │ Consumers   │ →   │ & Filtering │ →   │ Processor   │ →   │ Model      │ │
│  │             │     │             │     │             │     │            │ │
│  │ probes,     │     │ Geohash/H3  │     │ Validation, │     │ Edge speed │ │
│  │ incidents   │     │ grouping    │     │ Moderation  │     │ multipliers│ │
│  └─────────────┘     └─────────────┘     └──────┬──────┘     └──────┬─────┘ │
│                                                 │                   │        │
│                                                 ▼                   ▼        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                    Storage & API                                      │   │
│  │  • Redis: real-time speeds (edge_id → multiplier), incident list    │   │
│  │  • PostGIS: incident geometry, closure polygons                      │   │
│  │  • REST: /traffic/flow, /incidents (for Routing, clients)           │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 5. Data Flow Diagrams

### 5.1 Map Load (Tile Request Flow)

```
User pans/zooms map
        │
        ▼
┌───────────────────┐     Tile URLs (z/x/y)      ┌───────────────────┐
│  Map Client       │ ─────────────────────────→  │  CDN (Edge)       │
│  (MapLibre)      │                              │  Cloudflare/AWS   │
└───────────────────┘                              └────────┬────────┘
        ▲                                                   │
        │                                    Cache HIT → return tile
        │                                    Cache MISS
        │                                                   ▼
        │                                       ┌───────────────────┐
        │                                       │  Tile Service      │
        │                                       │  (Origin)         │
        │                                       └────────┬────────┘
        │                                                │
        │                                                ▼
        │                                       ┌───────────────────┐
        │                                       │  Object Store      │
        │                                       │  (S3/GCS)         │
        │                                       │  Vector/Raster    │
        │                                       └───────────────────┘
        │                                                │
        └────────────────────────────────────────────────┘
                        Tile bytes (PBF/PNG)
```

**Latency budget:** CDN hit ~50–150ms; Origin ~200–400ms. Target: p99 < 500ms.

### 5.2 Route Request Flow

```
Client: POST /v1/route { origin, dest, mode }
        │
        ▼
┌───────────────────┐
│  API Gateway      │  Auth, rate limit, validate
└────────┬──────────┘
         │
         ▼
┌───────────────────┐     Snap to graph       ┌───────────────────┐
│  Routing Service   │ ─────────────────────→  │  PostGIS          │
│                   │ ←─────────────────────  │  (nearest node)   │
└────────┬──────────┘     node_ids            └───────────────────┘
         │
         │  Fetch traffic weights (optional)
         ▼
┌───────────────────┐
│  Traffic Service  │  Edge speed multipliers
│  / Redis         │
└────────┬──────────┘
         │
         ▼
┌───────────────────┐
│  CH/MLD Router    │  Compute path, maneuvers
│  (in-memory)      │
└────────┬──────────┘
         │
         ▼
Response: { distance, duration, steps[], polyline }
```

**Latency budget:** Total p99 < 200ms. Graph lookup ~20ms, Routing ~100ms, Serialization ~20ms.

### 5.3 Real-Time Traffic Ingestion Flow

```
GPS Probes / User Reports / Authority Feeds
        │
        ▼
┌───────────────────┐     events
│  Ingestion API    │ ───────────────→  ┌───────────────────┐
│  or SDK           │                   │  Kafka Topic      │
└───────────────────┘                   │  traffic.raw       │
                                        └────────┬──────────┘
                                                 │
                                                 ▼
                                        ┌───────────────────┐
                                        │  Kafka Streams /  │
                                        │  Flink            │
                                        │  Aggregation by   │
                                        │  edge/geohash     │
                                        └────────┬──────────┘
                                                 │
                                                 ▼
                                        ┌───────────────────┐
                                        │  Kafka Topic       │
                                        │  traffic.processed │
                                        └────────┬──────────┘
                                                 │
                                                 ▼
                                        ┌───────────────────┐
                                        │  Traffic Service   │
                                        │  Consumers         │
                                        └────────┬──────────┘
                                                 │
                                    ┌────────────┴────────────┐
                                    ▼                         ▼
                          ┌─────────────────┐      ┌─────────────────┐
                          │  Redis           │      │  PostGIS        │
                          │  (edge speeds)   │      │  (incidents)    │
                          └─────────────────┘      └─────────────────┘
```

**End-to-end latency:** Raw event → Routing Service consumption: target < 30 seconds.

### 5.4 Offline Map Download Flow

```
User selects region (bbox / country)
        │
        ▼
┌───────────────────┐     Region + user_id
│  Mobile Client    │ ───────────────────→  ┌───────────────────┐
└───────────────────┘                        │  API Gateway      │
        ▲                                    └────────┬─────────┘
        │                                             │
        │                                             ▼
        │                                    ┌───────────────────┐
        │                                    │  User & Offline    │
        │                                    │  Service           │
        │                                    └────────┬─────────┘
        │                                             │
        │                         ┌───────────────────┼───────────────────┐
        │                         ▼                   ▼                   ▼
        │                  ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
        │                  │  Job Queue   │     │  PMTiles    │     │  Road Graph  │
        │                  │  (async)     │     │  Generator  │     │  Extract     │
        │                  └──────┬──────┘     └─────────────┘     └─────────────┘
        │                         │
        │                         ▼
        │                  ┌─────────────┐     Pack URL
        │                  │  Object     │ ─────────────────→  Client polls or
        │                  │  Store      │                       receives push
        │                  │  (pack)     │
        │                  └─────────────┘
        │
        └──────────────────  Client downloads pack, extracts to local DB
```

---

## 6. Deployment Architecture

### 6.1 Multi-Region Topology

```
                         ┌─────────────────────────────────────────────────────────────┐
                         │                    GLOBAL LOAD BALANCER                       │
                         │              (Latency-based / GeoDNS routing)                  │
                         └─────────────────────────────────────────────────────────────┘
                                            │
                    ┌───────────────────────┼───────────────────────┐
                    │                       │                       │
                    ▼                       ▼                       ▼
         ┌──────────────────┐    ┌──────────────────┐    ┌──────────────────┐
         │  REGION: US-EAST  │    │  REGION: EU-WEST  │    │  REGION: APAC     │
         │  (Primary)        │    │  (Primary)        │    │  (Primary)        │
         └────────┬─────────┘    └────────┬─────────┘    └────────┬─────────┘
                  │                       │                       │
                  │     ┌─────────────────┴─────────────────┐     │
                  │     │  Per-Region Stack                  │     │
                  │     │  ┌─────────────────────────────┐ │     │
                  │     │  │  K8s Cluster                  │ │     │
                  │     │  │  • API Gateway (Ingress)      │ │     │
                  │     │  │  • Geocoding, Routing, etc.   │ │     │
                  │     │  │  • Traffic, Places, User      │ │     │
                  │     │  └─────────────────────────────┘ │     │
                  │     │  ┌─────────────────────────────┐ │     │
                  │     │  │  Data (Regional Shards)       │ │     │
                  │     │  │  • PostGIS (Americas/EU/APAC)│ │     │
                  │     │  │  • Redis Cluster              │ │     │
                  │     │  │  • Elasticsearch             │ │     │
                  │     │  └─────────────────────────────┘ │     │
                  │     └──────────────────────────────────┘     │
                  │                                                       │
                  └───────────────────────┬───────────────────────────────┘
                                          │
                                          ▼
                         ┌─────────────────────────────────────────────────────────────┐
                         │  GLOBAL / SHARED                                             │
                         │  • Object Store (Tiles) - multi-region replication          │
                         │  • CDN - edge PoPs worldwide                                 │
                         │  • Kafka - multi-AZ per region; cross-region mirroring       │
                         └─────────────────────────────────────────────────────────────┘
```

### 6.2 Kubernetes Deployment (Per Region)

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│  Kubernetes Cluster (EKS/GKE/AKS)                                                 │
├─────────────────────────────────────────────────────────────────────────────────┤
│                                                                                  │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │  Ingress (NGINX / AWS ALB)                                                │   │
│  │  • TLS termination  • Path-based routing  • Health checks               │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                          │                                       │
│  ┌──────────────────────────────────────┼──────────────────────────────────────┐│
│  │  Namespace: map-platform              │                                      ││
│  │                                       ▼                                      ││
│  │  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────┐            ││
│  │  │ api-gw      │ │ geocoding   │ │ routing     │ │ places      │            ││
│  │  │ 3 replicas  │ │ 5 replicas  │ │ 10 replicas │ │ 5 replicas  │            ││
│  │  └─────────────┘ └─────────────┘ └─────────────┘ └─────────────┘            ││
│  │  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐                            ││
│  │  │ traffic     │ │ user-offline│ │ websocket-gw │                            ││
│  │  │ 5 replicas  │ │ 3 replicas  │ │ 3 replicas  │                            ││
│  │  └─────────────┘ └─────────────┘ └─────────────┘                            ││
│  └────────────────────────────────────────────────────────────────────────────┘│
│                                                                                  │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │  Service Mesh (Istio / Linkerd) - optional                               │   │
│  │  • mTLS  • Retry  • Timeout  • Observability                             │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                                                                  │
└─────────────────────────────────────────────────────────────────────────────────┘
```

### 6.3 Data Sharding Strategy

| Data Type | Sharding Key | Replication | Cross-Region |
|-----------|--------------|-------------|--------------|
| Road graph | Region (Americas, EMEA, APAC) | Read replicas in-region | No (latency) |
| POIs / Places | Geohash prefix | ES shards | No |
| Tiles | N/A (object store) | Multi-region replication | Yes (CDN) |
| Traffic weights | Region | Redis Cluster | No |
| User data | user_id | Primary + replica | Async replication |
| Kafka | Partition by region/geohash | Multi-AZ | Mirroring for DR |

---

## 7. Technology Choices

### 7.1 Technology Stack

| Layer | Technology | Rationale |
|-------|------------|-----------|
| **API Gateway** | Kong / AWS API Gateway / Envoy | Auth, rate limit, routing; battle-tested |
| **Geocoding** | Java / Go | Performance; rich geospatial libs |
| **Routing** | C++ (OSRM) / Rust (custom) | Native speed for graph algorithms |
| **Places** | Java / Go | Elasticsearch integration |
| **Traffic** | Java / Go + Kafka Streams | Streaming; stateful aggregation |
| **Tile Service** | Go / Rust | High concurrency; low memory |
| **PostGIS** | PostgreSQL + PostGIS | Industry standard for spatial; CH support |
| **Cache** | Redis Cluster | Sub-ms latency; pub/sub for real-time |
| **Search** | Elasticsearch | Full-text; geo queries; aggregations |
| **Streaming** | Apache Kafka | Durability; replay; exactly-once |
| **Object Store** | S3 / GCS | Tiles; offline packs; imagery |
| **CDN** | Cloudflare / AWS CloudFront | Global edge; tile caching |
| **Container** | Docker | Portability |
| **Orchestration** | Kubernetes | Auto-scaling; service discovery |
| **Observability** | OpenTelemetry, Prometheus, Grafana | Vendor-neutral; rich ecosystem |

### 7.2 Key Technology Rationale

**Routing: OSRM vs Custom**
- **OSRM**: Battle-tested; MLD/CH; OSM ecosystem. Use for MVP.
- **Custom (Rust)**: Full control; traffic integration; potential 2–3x latency win. Phase 2.

**Tiles: PMTiles vs Individual Tiles**
- **PMTiles**: Single-file; Range Requests; 70%+ size reduction; serverless-friendly. Preferred for vector.
- **Individual tiles**: Traditional; CDN-native. Use for raster where tooling expects it.

**Elasticsearch vs PostGIS for Geocoding**
- **Elasticsearch**: Full-text, fuzzy, autocomplete. Primary for forward geocode.
- **PostGIS**: Reverse geocode (nearest address); spatial relations. Both needed.

---

## 8. Cross-Cutting Concerns

### 8.1 Security Architecture

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│  SECURITY LAYERS                                                                  │
├─────────────────────────────────────────────────────────────────────────────────┤
│                                                                                  │
│  Edge          │  DDoS protection (Cloudflare/AWS Shield)                        │
│  │             │  TLS 1.3; Certificate pinning (mobile)                           │
│  ▼             │                                                                  │
│  API Gateway   │  API key validation; JWT for user APIs                           │
│  │             │  Rate limiting (token bucket); IP allowlists                      │
│  ▼             │                                                                  │
│  Services      │  mTLS (service mesh); least privilege IAM                       │
│  │             │  No secrets in code; Vault / managed secrets                       │
│  ▼             │                                                                  │
│  Data          │  Encryption at rest (AES-256); in-transit (TLS)                  │
│                │  PII hashing; audit logs                                         │
│                                                                                  │
└─────────────────────────────────────────────────────────────────────────────────┘
```

### 8.2 Observability Stack

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│  OBSERVABILITY                                                                   │
├─────────────────────────────────────────────────────────────────────────────────┤
│                                                                                  │
│  Traces     │  OpenTelemetry → Jaeger / Tempo / Datadog                          │
│             │  Trace ID propagation (W3C TraceContext)                            │
│             │  SLO: p99 route < 200ms; p99 geocode < 100ms                        │
│             │                                                                   │
│  Metrics    │  Prometheus (scrape) + Grafana (dashboards)                        │
│             │  RED: Rate, Errors, Duration per endpoint                           │
│             │  USE: Utilization, Saturation, Errors (infra)                      │
│             │  Alertmanager → PagerDuty                                           │
│             │                                                                   │
│  Logs       │  Structured JSON (Fluent Bit / Vector) → Loki / OpenSearch        │
│             │  Log levels; correlation with trace_id                             │
│             │                                                                   │
│  RUM        │  Client-side: Web Vitals, tile load time, API latency               │
│             │  Sentry for frontend errors                                        │
│                                                                                  │
└─────────────────────────────────────────────────────────────────────────────────┘
```

### 8.3 Resilience Patterns

| Pattern | Where | How |
|---------|-------|-----|
| **Circuit Breaker** | API Gateway → Backend | Open circuit after N failures; fallback response |
| **Retry with Backoff** | All service-to-service | Exponential backoff; idempotent ops only |
| **Bulkhead** | Thread pools / Goroutines | Isolate failure domains |
| **Fallback** | Geocoding | Return admin centroid if exact match fails |
| **Fallback** | Traffic | Use historical speed if real-time unavailable |
| **Fallback** | Tiles | Serve lower zoom if tile missing |
| **Timeouts** | All calls | Default 5s; route 2s; geocode 500ms |
| **Health Checks** | K8s liveness/readiness | /health, /ready per service |
| **Chaos Engineering** | Staging | Random pod kill; latency injection |

---

## 9. Capacity & Scaling

### 9.1 Back-of-Envelope (10M MAU)

| Component | Estimate | Notes |
|-----------|----------|-------|
| Daily active users | ~2M | 20% of MAU |
| Tile requests | ~500M/day | ~30 tiles/session × 2M |
| Geocoding | ~20M/day | ~10/search session |
| Routing | ~15M/day | ~7/dir session |
| QPS (peak) | ~20K | 3× average |
| Storage (tiles) | ~500GB | Vector global Z0–14 |
| PostGIS (graph) | ~200GB | Per region |
| Redis cache | ~100GB | Hot data |

### 9.2 Auto-Scaling Triggers

| Service | Metric | Min | Max | Scale-up |
|---------|--------|-----|-----|----------|
| API Gateway | RPS | 3 | 20 | CPU > 70% |
| Geocoding | Latency p99 | 5 | 30 | p99 > 80ms |
| Routing | Queue depth | 10 | 50 | Queue > 10 |
| Tile | Cache miss rate | 2 | 10 | Miss > 15% |
| Traffic | Kafka lag | 3 | 15 | Lag > 1000 |

---

## 10. Failure Modes & Mitigations

| Failure | Impact | Mitigation |
|---------|--------|------------|
| PostGIS down (region) | No routing/geocode in region | Failover to replica; cross-region fallback (degraded) |
| Redis down | Cache miss; rate limit reset | Degrade to DB; relax rate limit; restore from persistence |
| Kafka backlog | Stale traffic data | Scale consumers; replay; use historical |
| CDN outage | High origin load; slower tiles | Multiple CDN; origin scale; static fallback |
| API Gateway overload | 503 | Auto-scale; circuit break; queue |
| Single AZ outage | Regional degradation | Multi-AZ; RTO < 15 min |
| Full region loss | Regional outage | Geo failover; read-only mode from replica region |

---

## 11. Migration & Rollout Strategy

### 11.1 Phased Rollout

| Phase | Scope | Duration | Success Criteria |
|-------|-------|----------|------------------|
| **Phase 1** | Single region (US); core services | 3 months | Map, geocode, route < SLAs |
| **Phase 2** | EU region; traffic; places | 2 months | Traffic in routing; POI search |
| **Phase 3** | APAC; offline; transit | 2 months | Offline packs; GTFS routing |
| **Phase 4** | Indoor; Street View; scale | Ongoing | 10M+ MAU |

### 11.2 Feature Flags

- Traffic integration in routing (can disable if Kafka issues)
- New routing algorithm (A/B test)
- PMTiles vs individual tiles (gradual migration)
- API version (v1 vs v2 coexistence)

---

## 12. Open Questions & Decisions

| ID | Question | Options | Recommendation |
|----|----------|---------|-----------------|
| D-001 | OSRM vs custom routing | OSRM, Valhalla, custom Rust | OSRM for MVP; evaluate Valhalla |
| D-002 | REST vs gRPC for internal | REST, gRPC, both | REST external; gRPC internal (routing) |
| D-003 | Kafka vs Pub/Sub | Kafka, GCP Pub/Sub, AWS Kinesis | Kafka (portability; ecosystem) |
| D-004 | Service mesh | Istio, Linkerd, none | Linkerd (lightweight) or defer |
| D-005 | Multi-region DB replication | Sync, async, read replicas | Async for user data; read replica for PostGIS |

---

## 13. References

- [req.md](req.md) — Map Platform Requirements
- [C4 Model](https://c4model.com/) — Architecture diagramming
- [OSRM](https://github.com/Project-OSRM/osrm-backend) — Routing engine
- [PMTiles](https://github.com/protomaps/pmtiles) — Tile format
- [Google Maps Architecture](https://developers.google.com/maps/architecture)
- [PostGIS](https://postgis.net/) — Spatial database
- [OpenTelemetry](https://opentelemetry.io/) — Observability
- [Kafka Streams](https://kafka.apache.org/documentation/streams/) — Stream processing

---

## 14. Revision History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0 | 2025-02-12 | — | Initial High-Level Design |

---

*This HLD is the architectural blueprint for the Map Platform. Implementation (LLD, code) must conform to these design decisions unless explicitly changed through an architecture review.*
