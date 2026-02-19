package com.sabya.map.geocoding;

import com.sabya.map.api.contract.model.GeocodeRequest;
import com.sabya.map.api.contract.model.GeocodeResponse;
import com.sabya.map.api.contract.model.GeocodeResult;
import com.sabya.map.api.contract.model.ReverseGeocodeRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1")
public class GeocodeController {

	private final GeocodeService geocodeService;

	public GeocodeController(GeocodeService geocodeService) {
		this.geocodeService = geocodeService;
	}

	@PostMapping("/geocode")
	public ResponseEntity<GeocodeResponse> geocode(@RequestBody GeocodeRequest request) {
		if (request.query() == null || request.query().isBlank()) {
			return ResponseEntity.badRequest().build();
		}
		List<GeocodeResult> results = geocodeService.forwardGeocode(request.query());
		return ResponseEntity.ok(new GeocodeResponse(results));
	}

	@PostMapping("/reverse-geocode")
	public ResponseEntity<GeocodeResult> reverseGeocode(@RequestBody ReverseGeocodeRequest request) {
		GeocodeResult result = geocodeService.reverseGeocode(request.lat(), request.lng());
		return result != null ? ResponseEntity.ok(result) : ResponseEntity.notFound().build();
	}

	@GetMapping("/geocode/autocomplete")
	public ResponseEntity<List<AutocompleteSuggestion>> autocomplete(
			@RequestParam("q") String query,
			@RequestParam(value = "limit", defaultValue = "5") int limit) {
		if (query == null || query.isBlank()) {
			return ResponseEntity.ok(List.of());
		}
		return ResponseEntity.ok(geocodeService.autocomplete(query, Math.min(limit, 10)));
	}

	public record AutocompleteSuggestion(String id, String label, double lat, double lng) {}
}
