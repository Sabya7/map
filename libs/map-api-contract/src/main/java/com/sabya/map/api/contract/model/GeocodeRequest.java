package com.sabya.map.api.contract.model;

import com.fasterxml.jackson.annotation.JsonProperty;


public record GeocodeRequest(@JsonProperty("query") String query) {}
