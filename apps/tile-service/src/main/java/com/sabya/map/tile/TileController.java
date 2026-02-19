package com.sabya.map.tile;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;

@RestController
public class TileController {

	private static final Path TILES_BASE = Path.of("data/tiles");

	@GetMapping("/tiles/{z}/{x}/{y}.pbf")
	public ResponseEntity<byte[]> getTile(
			@PathVariable int z,
			@PathVariable int x,
			@PathVariable int y) {
		Path tilePath = TILES_BASE.resolve(z + "/" + x + "/" + y + ".pbf");
		if (!Files.exists(tilePath)) {
			return ResponseEntity.notFound().build();
		}
		try {
			byte[] bytes = Files.readAllBytes(tilePath);
			return ResponseEntity.ok()
					.header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
					.header(HttpHeaders.CONTENT_TYPE, "application/vnd.mapbox-vector-tile")
					.body(bytes);
		} catch (Exception e) {
			return ResponseEntity.internalServerError().build();
		}
	}

	@GetMapping("/styles/default.json")
	public ResponseEntity<String> getStyle() {
		String style = """
				{
				  "version": 8,
				  "sources": {
				    "tiles": {
				      "type": "vector",
				      "tiles": ["http://localhost:8083/tiles/{z}/{x}/{y}.pbf"],
				      "minzoom": 0,
				      "maxzoom": 14
				    }
				  },
				  "layers": []
				}
				""";
		return ResponseEntity.ok()
				.header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
				.header(HttpHeaders.CONTENT_TYPE, "application/json")
				.body(style);
	}
}
