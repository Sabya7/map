package com.sabya.map.api.contract.model;

import com.fasterxml.jackson.annotation.JsonProperty;


public record PlaceResult(
	@JsonProperty("id") String id,
	@JsonProperty("name") String name,
	@JsonProperty("lat") double lat,
	@JsonProperty("lng") double lng,
	@JsonProperty("category") String category
) {}
