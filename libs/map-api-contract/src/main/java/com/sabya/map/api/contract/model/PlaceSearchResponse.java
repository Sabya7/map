package com.sabya.map.api.contract.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;


public record PlaceSearchResponse(
	@JsonProperty("results") List<PlaceResult> results
) {}
