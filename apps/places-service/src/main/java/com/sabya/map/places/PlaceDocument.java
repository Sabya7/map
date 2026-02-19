package com.sabya.map.places;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.GeoPointField;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;

@Document(indexName = "places")
public class PlaceDocument {

	@Id
	private String id;
	private String name;
	private String category;
	@GeoPointField
	private GeoPoint location;

	public PlaceDocument() {}

	public PlaceDocument(String id, String name, String category, double lat, double lng) {
		this.id = id;
		this.name = name;
		this.category = category;
		this.location = new GeoPoint(lat, lng);
	}

	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public GeoPoint getLocation() { return location; }
	public void setLocation(GeoPoint location) { this.location = location; }
}
