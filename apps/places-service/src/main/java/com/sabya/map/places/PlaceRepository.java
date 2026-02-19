package com.sabya.map.places;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

import java.util.List;

public interface PlaceRepository extends ElasticsearchRepository<PlaceDocument, String> {

	List<PlaceDocument> findByNameContainingIgnoreCase(String name);
}
