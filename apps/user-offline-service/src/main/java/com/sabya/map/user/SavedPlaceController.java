package com.sabya.map.user;

import com.sabya.map.api.contract.model.PlaceResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/places/saved")
public class SavedPlaceController {

	private final JdbcTemplate jdbc;

	public SavedPlaceController(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@GetMapping
	public List<PlaceResult> list(@RequestParam(value = "user_id", defaultValue = "default") String userId) {
		return jdbc.query(
				"SELECT place_id as id, name, lat, lng, 'saved' as category FROM saved_places WHERE user_id = ?",
				(rs, i) -> new PlaceResult(
						rs.getString("id"), rs.getString("name"),
						rs.getDouble("lat"), rs.getDouble("lng"), rs.getString("category")),
				userId);
	}

	@PostMapping
	public void save(@RequestBody Map<String, Object> body) {
		String userId = (String) body.getOrDefault("user_id", "default");
		String placeId = (String) body.get("place_id");
		String name = (String) body.getOrDefault("name", "");
		double lat = ((Number) body.getOrDefault("lat", 0)).doubleValue();
		double lng = ((Number) body.getOrDefault("lng", 0)).doubleValue();
		jdbc.update(
				"INSERT INTO saved_places (user_id, place_id, name, lat, lng) VALUES (?,?,?,?,?) ON CONFLICT (user_id, place_id) DO UPDATE SET name=EXCLUDED.name, lat=EXCLUDED.lat, lng=EXCLUDED.lng",
				userId, placeId, name, lat, lng);
	}
}
