import React, { useState, useCallback, useRef } from 'react';
import maplibregl from 'maplibre-gl';
import 'maplibre-gl/dist/maplibre-gl.css';
import polyline from '@mapbox/polyline';

const API_BASE = 'http://localhost:8080';

function App() {
	const mapContainer = React.useRef<HTMLDivElement>(null);
	const map = React.useRef<maplibregl.Map | null>(null);
	const routeSourceId = React.useRef<string | null>(null);
	const [searchQuery, setSearchQuery] = useState('');
	const [suggestions, setSuggestions] = useState<Array<{ id: string; label: string; lat: number; lng: number }>>([]);
	const [from, setFrom] = useState('');
	const [to, setTo] = useState('');
	const [route, setRoute] = useState<{
		distance: number;
		duration: number;
		steps: Array<{ instruction: string; distance: number; duration: number }>;
		polyline: string;
	} | null>(null);

	React.useEffect(() => {
		if (!mapContainer.current) return;
		map.current = new maplibregl.Map({
			container: mapContainer.current,
			style: 'https://demotiles.maplibre.org/style.json',
			center: [-74.006, 40.7128],
			zoom: 12,
		});
		return () => map.current?.remove();
	}, []);

	const fetchAutocomplete = useCallback(
		async (q: string) => {
			if (!q.trim()) {
				setSuggestions([]);
				return;
			}
			const res = await fetch(`${API_BASE}/v1/geocode/autocomplete?q=${encodeURIComponent(q)}&limit=5`);
			const data = await res.json();
			setSuggestions(data);
		},
		[]
	);

	React.useEffect(() => {
		const t = setTimeout(() => fetchAutocomplete(searchQuery), 300);
		return () => clearTimeout(t);
	}, [searchQuery, fetchAutocomplete]);

	const selectLocation = (lat: number, lng: number, label: string) => {
		map.current?.flyTo({ center: [lng, lat], zoom: 14 });
		new maplibregl.Marker().setLngLat([lng, lat]).addTo(map.current!);
		setSuggestions([]);
		setSearchQuery(label);
	};

	const getDirections = async () => {
		if (!from || !to) return;
		const geocode = async (q: string) => {
			const res = await fetch(`${API_BASE}/v1/geocode`, {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify({ query: q }),
			});
			const data = await res.json();
			const r = data.results?.[0];
			return r ? { lat: r.lat, lng: r.lng } : null;
		};
		const origin = await geocode(from);
		const dest = await geocode(to);
		if (!origin || !dest) return;
		const res = await fetch(`${API_BASE}/v1/route`, {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify({
				origin: { lat: origin.lat, lng: origin.lng },
				destination: { lat: dest.lat, lng: dest.lng },
			}),
		});
		const data = await res.json();
		setRoute(data);
		if (data.polyline && map.current) {
			try {
				const decoded = polyline.decode(data.polyline);
				const coords = decoded.map((p) => [p[1], p[0]] as [number, number]);
				const geojson = { type: 'Feature', properties: {}, geometry: { type: 'LineString', coordinates: coords } };
				if (routeSourceId.current) {
					const src = map.current.getSource(routeSourceId.current);
					if (src && 'setData' in src) (src as maplibregl.GeoJSONSource).setData(geojson as GeoJSON.Feature);
				} else {
					map.current.addSource('route', { type: 'geojson', data: geojson });
					map.current.addLayer({ id: 'route-line', type: 'line', source: 'route', paint: { 'line-color': '#3388ff', 'line-width': 4 } });
					routeSourceId.current = 'route';
				}
				if (coords.length >= 2) {
					const b = coords.reduce((b, c) => ({ min: [Math.min(b.min[0], c[0]), Math.min(b.min[1], c[1])], max: [Math.max(b.max[0], c[0]), Math.max(b.max[1], c[1])] }), { min: [999, 999], max: [-999, -999] });
					map.current.fitBounds([b.min, b.max], { padding: 50 });
				}
			} catch (_) {}
		}
	};

	return (
		<div style={{ position: 'relative', width: '100vw', height: '100vh' }}>
			<div ref={mapContainer} style={{ width: '100%', height: '100%' }} />
			<div
				style={{
					position: 'absolute',
					top: 10,
					left: 10,
					zIndex: 1,
					background: 'white',
					padding: 10,
					borderRadius: 8,
					boxShadow: '0 2px 6px rgba(0,0,0,0.2)',
					minWidth: 280,
				}}
			>
				<input
					placeholder="Search..."
					value={searchQuery}
					onChange={(e) => setSearchQuery(e.target.value)}
					style={{ width: '100%', padding: 8, marginBottom: 8 }}
				/>
				{suggestions.length > 0 && (
					<ul style={{ margin: 0, padding: 0, listStyle: 'none', maxHeight: 200, overflow: 'auto' }}>
						{suggestions.map((s) => (
							<li
								key={s.id}
								onClick={() => selectLocation(s.lat, s.lng, s.label)}
								style={{ padding: '8px', cursor: 'pointer', borderBottom: '1px solid #eee' }}
							>
								{s.label}
							</li>
						))}
					</ul>
				)}
				<input
					placeholder="From"
					value={from}
					onChange={(e) => setFrom(e.target.value)}
					style={{ width: '100%', padding: 8, marginTop: 8 }}
				/>
				<input
					placeholder="To"
					value={to}
					onChange={(e) => setTo(e.target.value)}
					style={{ width: '100%', padding: 8, marginTop: 4 }}
				/>
				<button onClick={getDirections} style={{ marginTop: 8, padding: '8px 16px', width: '100%' }}>
					Get Directions
				</button>
				{route && (
					<div style={{ marginTop: 12, fontSize: 12 }}>
						<div>
							{(route.distance / 1000).toFixed(1)} km • {Math.round(route.duration / 60)} min
						</div>
						{route.steps?.slice(0, 3).map((s, i) => (
							<div key={i}>{s.instruction}</div>
						))}
					</div>
				)}
			</div>
		</div>
	);
}

export default App;
