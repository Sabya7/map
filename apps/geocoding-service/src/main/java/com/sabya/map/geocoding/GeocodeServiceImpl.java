package com.sabya.map.geocoding;

import com.sabya.map.api.contract.model.GeocodeResult;
import com.sabya.map.common.validation.Coordinates;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class GeocodeServiceImpl implements GeocodeService {

	private final JdbcTemplate jdbcTemplate;
	private final StringRedisTemplate redisTemplate;
	private final boolean cacheEnabled;

	public GeocodeServiceImpl(JdbcTemplate jdbcTemplate,
			@Autowired(required = false) StringRedisTemplate redisTemplate) {
		this.jdbcTemplate = jdbcTemplate;
		this.redisTemplate = redisTemplate;
		this.cacheEnabled = redisTemplate != null;
	}

	@Override
	public List<GeocodeResult> forwardGeocode(String query) {
		if (query == null || query.isBlank()) {
			return List.of();
		}
		String normalized = query.trim().toLowerCase();
		if (cacheEnabled) {
			String cacheKey = "geocode:fwd:" + Integer.toHexString(normalized.hashCode());
			String cached = redisTemplate.opsForValue().get(cacheKey);
			if (cached != null) {
				return JsonUtil.parseGeocodeList(cached);
			}
		}

		List<GeocodeResult> results = jdbcTemplate.query(
				"""
				SELECT id, lat, lng, formatted_address, street, city, state, country, postcode
				FROM addresses
				WHERE LOWER(city) LIKE ? OR LOWER(formatted_address) LIKE ?
				ORDER BY city NULLS LAST
				LIMIT 10
				""",
				(rs, rowNum) -> toGeocodeResult(rs),
				"%" + normalized + "%",
				"%" + normalized + "%"
		);

		if (cacheEnabled && !results.isEmpty()) {
			redisTemplate.opsForValue().set("geocode:fwd:" + Integer.toHexString(normalized.hashCode()),
					JsonUtil.toJson(results), 24, TimeUnit.HOURS);
		}
		return results;
	}

	@Override
	public GeocodeResult reverseGeocode(double lat, double lng) {
		Coordinates.validate(lat, lng);
		if (cacheEnabled) {
			String cacheKey = "geocode:rev:" + String.format("%.4f", lat) + ":" + String.format("%.4f", lng);
			String cached = redisTemplate.opsForValue().get(cacheKey);
			if (cached != null) {
				return JsonUtil.parseGeocodeResult(cached);
			}
		}

		GeocodeResult result = jdbcTemplate.query(
				"""
				SELECT id, lat, lng, formatted_address, street, city, state, country, postcode
				FROM addresses
				ORDER BY geom <-> ST_SetSRID(ST_MakePoint(?, ?), 4326)
				LIMIT 1
				""",
				rs -> rs.next() ? toGeocodeResult(rs) : null,
				lng, lat
		);

		if (cacheEnabled && result != null) {
			String cacheKey = "geocode:rev:" + String.format("%.4f", lat) + ":" + String.format("%.4f", lng);
			redisTemplate.opsForValue().set(cacheKey, JsonUtil.toJson(result), 24, TimeUnit.HOURS);
		}
		return result;
	}

	@Override
	public List<GeocodeController.AutocompleteSuggestion> autocomplete(String query, int limit) {
		if (query == null || query.isBlank()) {
			return List.of();
		}
		String normalized = query.trim().toLowerCase();
		if (cacheEnabled) {
			String cacheKey = "geocode:ac:" + Integer.toHexString(normalized.hashCode()) + ":" + limit;
			String cached = redisTemplate.opsForValue().get(cacheKey);
			if (cached != null) {
				return JsonUtil.parseAutocompleteList(cached);
			}
		}

		List<GeocodeController.AutocompleteSuggestion> results = jdbcTemplate.query(
				"""
				SELECT id, lat, lng, formatted_address
				FROM addresses
				WHERE LOWER(city) LIKE ? OR LOWER(formatted_address) LIKE ?
				ORDER BY city NULLS LAST
				LIMIT ?
				""",
				(rs, rowNum) -> new GeocodeController.AutocompleteSuggestion(
						String.valueOf(rs.getLong("id")),
						rs.getString("formatted_address"),
						rs.getDouble("lat"),
						rs.getDouble("lng")
				),
				"%" + normalized + "%",
				"%" + normalized + "%",
				limit
		);

		if (cacheEnabled) {
			String cacheKey = "geocode:ac:" + Integer.toHexString(normalized.hashCode()) + ":" + limit;
			redisTemplate.opsForValue().set(cacheKey, JsonUtil.toJsonAutocomplete(results), 5, TimeUnit.MINUTES);
		}
		return results;
	}

	private GeocodeResult toGeocodeResult(java.sql.ResultSet rs) throws java.sql.SQLException {
		Map<String, String> components = new HashMap<>();
		Optional.ofNullable(rs.getString("street")).ifPresent(s -> components.put("street", s));
		Optional.ofNullable(rs.getString("city")).ifPresent(s -> components.put("city", s));
		Optional.ofNullable(rs.getString("state")).ifPresent(s -> components.put("state", s));
		Optional.ofNullable(rs.getString("country")).ifPresent(s -> components.put("country", s));
		Optional.ofNullable(rs.getString("postcode")).ifPresent(s -> components.put("postcode", s));
		return new GeocodeResult(
				rs.getDouble("lat"),
				rs.getDouble("lng"),
				rs.getString("formatted_address"),
				components
		);
	}
}
