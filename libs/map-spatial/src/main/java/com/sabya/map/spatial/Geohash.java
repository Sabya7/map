package com.sabya.map.spatial;

import com.sabya.map.common.exception.ValidationException;
import com.sabya.map.common.validation.Coordinates;


public final class Geohash {

	private static final String BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz";

	private Geohash() {}

	public static String encode(double lat, double lng) {
		return encode(lat, lng, 12);
	}

	public static String encode(double lat, double lng, int precision) {
		Coordinates.validate(lat, lng);
		if (precision < 1 || precision > 12) {
			throw new ValidationException("Precision must be between 1 and 12, got: " + precision);
		}

		double[] latRange = {-90.0, 90.0};
		double[] lngRange = {-180.0, 180.0};
		StringBuilder hash = new StringBuilder();
		boolean even = true;

		for (int i = 0; i < precision * 5; i++) {
			int val;
			if (even) {
				double mid = (lngRange[0] + lngRange[1]) / 2;
				if (lng > mid) {
					val = 1;
					lngRange[0] = mid;
				} else {
					val = 0;
					lngRange[1] = mid;
				}
			} else {
				double mid = (latRange[0] + latRange[1]) / 2;
				if (lat > mid) {
					val = 1;
					latRange[0] = mid;
				} else {
					val = 0;
					latRange[1] = mid;
				}
			}
			hash.append(val);
			even = !even;
		}

		StringBuilder result = new StringBuilder();
		for (int i = 0; i < precision; i++) {
			int idx = 0;
			for (int j = 0; j < 5; j++) {
				idx = (idx << 1) | (hash.charAt(i * 5 + j) == '1' ? 1 : 0);
			}
			result.append(BASE32.charAt(idx));
		}
		return result.toString();
	}

	public static double[] decode(String geohash) {
		if (geohash == null || geohash.isEmpty()) {
			throw new ValidationException("Geohash cannot be null or empty");
		}

		double[] latRange = {-90.0, 90.0};
		double[] lngRange = {-180.0, 180.0};
		boolean even = true;

		for (char c : geohash.toLowerCase().toCharArray()) {
			int idx = BASE32.indexOf(c);
			if (idx < 0) {
				throw new ValidationException("Invalid geohash character: " + c);
			}
			for (int i = 4; i >= 0; i--) {
				int bit = (idx >> i) & 1;
				if (even) {
					double mid = (lngRange[0] + lngRange[1]) / 2;
					if (bit == 1) {
						lngRange[0] = mid;
					} else {
						lngRange[1] = mid;
					}
				} else {
					double mid = (latRange[0] + latRange[1]) / 2;
					if (bit == 1) {
						latRange[0] = mid;
					} else {
						latRange[1] = mid;
					}
				}
				even = !even;
			}
		}

		double lat = (latRange[0] + latRange[1]) / 2;
		double lng = (lngRange[0] + lngRange[1]) / 2;
		return new double[]{lat, lng};
	}
}
