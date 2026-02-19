package com.sabya.map.places;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class PlaceDataLoader implements CommandLineRunner {

	private final PlaceRepository placeRepository;

	public PlaceDataLoader(PlaceRepository placeRepository) {
		this.placeRepository = placeRepository;
	}

	@Override
	public void run(String... args) {
		try {
			if (placeRepository.count() > 0) return;
			placeRepository.save(new PlaceDocument("1", "Starbucks Coffee", "coffee", 40.7128, -74.0060));
			placeRepository.save(new PlaceDocument("2", "Blue Bottle Coffee", "coffee", 40.7200, -74.0100));
			placeRepository.save(new PlaceDocument("3", "McDonald's", "restaurant", 40.7150, -74.0080));
			placeRepository.save(new PlaceDocument("4", "Central Park", "park", 40.7851, -73.9654));
			placeRepository.save(new PlaceDocument("5", "Times Square", "landmark", 40.7580, -73.9855));
		} catch (Exception ignored) {}
	}
}
