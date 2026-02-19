package com.sabya.map.api.contract.model;

import com.fasterxml.jackson.annotation.JsonProperty;


public record RouteRequest(
	@JsonProperty("origin") LatLng origin,
	@JsonProperty("destination") LatLng destination,
	@JsonProperty("mode") String mode
) {
	public RouteRequest(LatLng origin, LatLng destination) {
		this(origin, destination, "driving");
	}
}
