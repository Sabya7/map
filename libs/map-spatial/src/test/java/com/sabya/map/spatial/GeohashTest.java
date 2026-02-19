package com.sabya.map.spatial;

import com.sabya.map.common.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeohashTest {

	@Test
	void encodeDecode_roundTrip() {
		double lat = 40.7128;
		double lng = -74.0060;
		String hash = Geohash.encode(lat, lng);
		double[] decoded = Geohash.decode(hash);
		assertEquals(lat, decoded[0], 0.0001);
		assertEquals(lng, decoded[1], 0.0001);
	}

	@Test
	void encode_validPrecision() {
		String hash = Geohash.encode(0, 0, 5);
		assertEquals(5, hash.length());
	}

	@Test
	void decode_invalidCharacter_throws() {
		assertThrows(ValidationException.class, () -> Geohash.decode("invalid!"));
	}

	@Test
	void decode_empty_throws() {
		assertThrows(ValidationException.class, () -> Geohash.decode(""));
	}
}
