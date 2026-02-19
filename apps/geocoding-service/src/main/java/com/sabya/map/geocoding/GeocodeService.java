package com.sabya.map.geocoding;

import com.sabya.map.api.contract.model.GeocodeResult;

import java.util.List;

public interface GeocodeService {

	List<GeocodeResult> forwardGeocode(String query);

	GeocodeResult reverseGeocode(double lat, double lng);

	List<GeocodeController.AutocompleteSuggestion> autocomplete(String query, int limit);
}
