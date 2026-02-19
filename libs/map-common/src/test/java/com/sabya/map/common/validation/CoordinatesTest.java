package com.sabya.map.common.validation;

import com.sabya.map.common.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoordinatesTest {

	@Test
	void validateLatitude_acceptsValidRange() {
		assertDoesNotThrow(() -> Coordinates.validateLatitude(0));
		assertDoesNotThrow(() -> Coordinates.validateLatitude(90));
		assertDoesNotThrow(() -> Coordinates.validateLatitude(-90));
	}

	@Test
	void validateLatitude_throwsForInvalid() {
		assertThrows(ValidationException.class, () -> Coordinates.validateLatitude(91));
		assertThrows(ValidationException.class, () -> Coordinates.validateLatitude(-91));
	}

	@Test
	void validateLongitude_acceptsValidRange() {
		assertDoesNotThrow(() -> Coordinates.validateLongitude(0));
		assertDoesNotThrow(() -> Coordinates.validateLongitude(180));
		assertDoesNotThrow(() -> Coordinates.validateLongitude(-180));
	}

	@Test
	void validateLongitude_throwsForInvalid() {
		assertThrows(ValidationException.class, () -> Coordinates.validateLongitude(181));
		assertThrows(ValidationException.class, () -> Coordinates.validateLongitude(-181));
	}

	@Test
	void isValidLatitude_returnsCorrectly() {
		assertTrue(Coordinates.isValidLatitude(0));
		assertTrue(Coordinates.isValidLatitude(90));
		assertFalse(Coordinates.isValidLatitude(91));
	}

	@Test
	void isValidLongitude_returnsCorrectly() {
		assertTrue(Coordinates.isValidLongitude(0));
		assertTrue(Coordinates.isValidLongitude(180));
		assertFalse(Coordinates.isValidLongitude(181));
	}
}
