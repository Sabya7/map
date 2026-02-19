package com.sabya.map.spatial;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoundingBoxTest {

	@Test
	void of_createsCorrectBounds() {
		BoundingBox bbox = BoundingBox.of(40.0, -74.0, 10);
		assertTrue(bbox.contains(40.0, -74.0));
		assertTrue(bbox.contains(40.05, -74.05));
		assertFalse(bbox.contains(50.0, -74.0));
	}

	@Test
	void contains_returnsCorrectly() {
		BoundingBox bbox = new BoundingBox(40, -74, 41, -73);
		assertTrue(bbox.contains(40.5, -73.5));
		assertFalse(bbox.contains(39, -74));
	}

	@Test
	void intersects_returnsCorrectly() {
		BoundingBox a = new BoundingBox(40, -74, 41, -73);
		BoundingBox b = new BoundingBox(40.5, -73.5, 41.5, -72.5);
		assertTrue(a.intersects(b));

		BoundingBox c = new BoundingBox(50, -80, 51, -79);
		assertFalse(a.intersects(c));
	}
}
