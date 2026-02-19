package com.sabya.map.api.contract.model;

import com.fasterxml.jackson.annotation.JsonProperty;


public record RouteStep(
	@JsonProperty("instruction") String instruction,
	@JsonProperty("distance") double distance,
	@JsonProperty("duration") double duration
) {}
