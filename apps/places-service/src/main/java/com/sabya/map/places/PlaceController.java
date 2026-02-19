package com.sabya.map.places;

import com.sabya.map.api.contract.model.PlaceResult;
import com.sabya.map.api.contract.model.PlaceSearchResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/v1/places")
public class PlaceController {

	private final PlaceRepository placeRepository;

	public PlaceController(PlaceRepository placeRepository) {
		this.placeRepository = placeRepository;
	}

	@GetMapping("/search")
	public PlaceSearchResponse search(@RequestParam("q") String query) {
		List<PlaceResult> results = placeRepository.findByNameContainingIgnoreCase(query).stream()
				.map(PlaceController::toPlaceResult)
				.collect(Collectors.toList());
		return new PlaceSearchResponse(results);
	}

	private static PlaceResult toPlaceResult(PlaceDocument p) {
		var loc = p.getLocation();
		return new PlaceResult(p.getId(), p.getName(),
				loc != null ? loc.getLat() : 0, loc != null ? loc.getLon() : 0, p.getCategory());
	}
}
