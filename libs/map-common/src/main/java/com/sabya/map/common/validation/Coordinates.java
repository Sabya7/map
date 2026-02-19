package com.sabya.map.common.validation;

import com.sabya.map.common.exception.ValidationException;


public final class Coordinates {

	private static final double MIN_LAT = -90.0;
	private static final double MAX_LAT = 90.0;
	private static final double MIN_LNG = -180.0;
	private static final double MAX_LNG = 180.0;

	private Coordinates() {}

	
	public static void validateLatitude(double lat) {
		if (lat < MIN_LAT || lat > MAX_LAT) {
			throw new ValidationException("Latitude must be between -90 and 90, got: " + lat);
		}
	}

	
	public static void validateLongitude(double lng) {
		if (lng < MIN_LNG || lng > MAX_LNG) {
			throw new ValidationException("Longitude must be between -180 and 180, got: " + lng);
		}
	}

	
	public static void validate(double lat, double lng) {
		validateLatitude(lat);
		validateLongitude(lng);
	}

	public static boolean isValidLatitude(double lat) {
		return lat >= MIN_LAT && lat <= MAX_LAT;
	}

	public static boolean isValidLongitude(double lng) {
		return lng >= MIN_LNG && lng <= MAX_LNG;
	}
}
