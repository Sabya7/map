package com.sabya.map.user;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/v1/offline")
public class OfflineStatusController {

	@GetMapping("/status/{id}")
	public Map<String, Object> status(@PathVariable String id) {
		return Map.of(
				"id", id,
				"status", "ready",
				"progress", 100,
				"expiresAt", java.time.Instant.now().plusSeconds(86400 * 30).toString()
		);
	}
}
