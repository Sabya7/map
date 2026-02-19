package com.sabya.map.routing;

import com.sabya.map.api.contract.model.LatLng;
import com.sabya.map.api.contract.model.RouteRequest;
import com.sabya.map.api.contract.model.RouteResponse;
import com.sabya.map.api.contract.model.RouteStep;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1")
public class RouteController {

	private final RestTemplate restTemplate = new RestTemplate();
	private final String osrmUrl;

	public RouteController(@Value("${routing.osrm.url:http://localhost:5000}") String osrmUrl) {
		this.osrmUrl = osrmUrl;
	}

	@PostMapping("/route")
	public ResponseEntity<RouteResponse> route(@RequestBody RouteRequest request) {
		LatLng origin = request.origin();
		LatLng dest = request.destination();
		String mode = request.mode() != null ? request.mode() : "driving";
		String profile = switch (mode.toLowerCase()) {
			case "walking" -> "walking";
			case "cycling" -> "cycling";
			default -> "driving";
		};
		String coords = String.format("%f,%f;%f,%f", origin.lng(), origin.lat(), dest.lng(), dest.lat());
		String url = osrmUrl + "/route/v1/" + profile + "/" + coords + "?overview=full&geometries=polyline&steps=true";

		try {
			@SuppressWarnings("unchecked")
			Map<String, Object> osrm = restTemplate.getForObject(url, Map.class);
			if (osrm == null || !"Ok".equals(osrm.get("code"))) {
				return ResponseEntity.notFound().build();
			}
			@SuppressWarnings("unchecked")
			List<Map<String, Object>> routes = (List<Map<String, Object>>) osrm.get("routes");
			if (routes == null || routes.isEmpty()) {
				return ResponseEntity.notFound().build();
			}
			Map<String, Object> route = routes.get(0);
			Object geom = route.get("geometry");
			String polyline = geom instanceof String s ? s : "";

			List<RouteStep> steps = List.of();
			@SuppressWarnings("unchecked")
			List<Map<String, Object>> legs = (List<Map<String, Object>>) route.get("legs");
			if (legs != null && !legs.isEmpty()) {
				@SuppressWarnings("unchecked")
				List<Map<String, Object>> stepList = (List<Map<String, Object>>) legs.get(0).get("steps");
				if (stepList != null) {
					steps = stepList.stream()
							.map(s -> {
								String instruction = "Continue";
								Object man = s.get("maneuver");
								if (man instanceof Map<?, ?> m && m.get("instruction") != null) {
									instruction = String.valueOf(m.get("instruction"));
								}
								double dist = s.get("distance") instanceof Number n ? n.doubleValue() : 0;
								double dur = s.get("duration") instanceof Number n ? n.doubleValue() : 0;
								return new RouteStep(instruction, dist, dur);
							})
							.toList();
				}
			}

			double distance = route.get("distance") instanceof Number n ? n.doubleValue() : 0;
			double duration = route.get("duration") instanceof Number n ? n.doubleValue() : 0;

			return ResponseEntity.ok(new RouteResponse(distance, duration, steps, polyline));
		} catch (Exception e) {
			return ResponseEntity.internalServerError().build();
		}
	}
}
