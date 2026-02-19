package com.sabya.map.traffic;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class TrafficConsumer {

	private final StringRedisTemplate redis;

	public TrafficConsumer(StringRedisTemplate redis) {
		this.redis = redis;
	}

	@KafkaListener(topics = "traffic.raw")
	public void consume(String message) {
		try {
			var map = new com.fasterxml.jackson.databind.ObjectMapper()
					.readValue(message, java.util.Map.class);
			TrafficEvent event = TrafficEvent.fromMap(map);
			if (!event.edgeId().isBlank()) {
				String key = "traffic:edge:" + event.edgeId();
				double multiplier = event.speedKmh() > 0 ? event.speedKmh() / 50.0 : 1.0;
				redis.opsForValue().set(key, String.valueOf(multiplier), 15, TimeUnit.MINUTES);
			}
		} catch (Exception ignored) {}
	}
}
