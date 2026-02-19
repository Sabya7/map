package com.sabya.map.traffic;

import java.util.Map;

public record TrafficEvent(String edgeId, double speedKmh) {

	@SuppressWarnings("unchecked")
	public static TrafficEvent fromMap(Map<String, Object> map) {
		String edgeId = String.valueOf(map.getOrDefault("edge_id", ""));
		Object speed = map.get("speed_kmh");
		double speedKmh = speed instanceof Number n ? n.doubleValue() : 0;
		return new TrafficEvent(edgeId, speedKmh);
	}
}
