package com.sabya.map.api.contract.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;


public record RouteResponse(
	@JsonProperty("distance") double distance,
	@JsonProperty("duration") double duration,
	@JsonProperty("steps") List<RouteStep> steps,
	@JsonProperty("polyline") String polyline
) {}
