package com.sabya.map.geocoding;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sabya.map.api.contract.model.GeocodeResult;

import java.util.List;

final class JsonUtil {

	private static final ObjectMapper MAPPER = new ObjectMapper();

	static String toJson(List<GeocodeResult> results) {
		try {
			return MAPPER.writeValueAsString(results);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	static String toJson(GeocodeResult result) {
		try {
			return MAPPER.writeValueAsString(result);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	static List<GeocodeResult> parseGeocodeList(String json) {
		try {
			return MAPPER.readValue(json, new TypeReference<>() {});
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	static GeocodeResult parseGeocodeResult(String json) {
		try {
			return MAPPER.readValue(json, GeocodeResult.class);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	static String toJsonAutocomplete(List<GeocodeController.AutocompleteSuggestion> list) {
		try {
			return MAPPER.writeValueAsString(list);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	static List<GeocodeController.AutocompleteSuggestion> parseAutocompleteList(String json) {
		try {
			return MAPPER.readValue(json, new TypeReference<>() {});
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}
}
