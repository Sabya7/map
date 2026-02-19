package com.sabya.map.traffic;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/v1")
public class IncidentController {

	private final Map<String, Incident> incidents = new ConcurrentHashMap<>();

	@GetMapping("/incidents")
	public List<Incident> getIncidents(@RequestParam(value = "bbox", required = false) String bbox) {
		return List.copyOf(incidents.values());
	}

	@PostMapping("/incidents")
	public Incident addIncident(@RequestBody IncidentRequest req) {
		String id = "inc-" + System.currentTimeMillis();
		Incident incident = new Incident(id, req.lat(), req.lng(),
				req.type() != null ? req.type() : "", req.description() != null ? req.description() : "");
		incidents.put(id, incident);
		return incident;
	}

	public record Incident(String id, double lat, double lng, String type, String description) {}
	public record IncidentRequest(double lat, double lng, String type, String description) {}
}
