package com.sabya.map.api.contract.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;


public record GeocodeResult(
	@JsonProperty("lat") double lat,
	@JsonProperty("lng") double lng,
	@JsonProperty("formattedAddress") String formattedAddress,
	@JsonProperty("addressComponents") Map<String, String> addressComponents
) {}
