package com.sabya.map.api.contract.model;

import com.fasterxml.jackson.annotation.JsonProperty;


public record ReverseGeocodeRequest(
	@JsonProperty("lat") double lat,
	@JsonProperty("lng") double lng
) {}
