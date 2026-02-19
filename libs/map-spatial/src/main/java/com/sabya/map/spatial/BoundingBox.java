package com.sabya.map.spatial;

import com.sabya.map.common.validation.Coordinates;


public record BoundingBox(double minLat, double minLng, double maxLat, double maxLng) {

	private static final double EARTH_RADIUS_KM = 6371.0;
	private static final double KM_PER_DEGREE_LAT = 111.0;
	private static final double KM_PER_DEGREE_LNG_AT_EQUATOR = 111.32;

	public BoundingBox {
		Coordinates.validate(minLat, minLng);
		Coordinates.validate(maxLat, maxLng);
		if (minLat > maxLat || minLng > maxLng) {
			throw new IllegalArgumentException("Invalid bbox: min must be less than max");
		}
	}

	
	public static BoundingBox of(double centerLat, double centerLng, double radiusKm) {
		Coordinates.validate(centerLat, centerLng);
		if (radiusKm <= 0) {
			throw new IllegalArgumentException("Radius must be positive, got: " + radiusKm);
		}

		double latDelta = radiusKm / KM_PER_DEGREE_LAT;
		double lngDelta = radiusKm / (KM_PER_DEGREE_LNG_AT_EQUATOR * Math.cos(Math.toRadians(centerLat)));

		return new BoundingBox(
			Math.max(-90, centerLat - latDelta),
			Math.max(-180, centerLng - lngDelta),
			Math.min(90, centerLat + latDelta),
			Math.min(180, centerLng + lngDelta)
		);
	}

	public boolean contains(double lat, double lng) {
		return lat >= minLat && lat <= maxLat && lng >= minLng && lng <= maxLng;
	}

	public boolean intersects(BoundingBox other) {
		return !(other.maxLat < minLat || other.minLat > maxLat ||
			other.maxLng < minLng || other.minLng > maxLng);
	}
}
