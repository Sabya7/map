package com.sabya.map.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Component
public class RateLimitGatewayFilterFactory extends AbstractGatewayFilterFactory<RateLimitGatewayFilterFactory.Config> {

	private final ReactiveStringRedisTemplate redis;

	public RateLimitGatewayFilterFactory(ReactiveStringRedisTemplate redis) {
		super(Config.class);
		this.redis = redis;
	}

	@Override
	public GatewayFilter apply(Config config) {
		int limit = config.getLimit() > 0 ? config.getLimit() : 100;
		return (exchange, chain) -> {
			String key = "rl:" + (exchange.getRequest().getHeaders().getFirst("X-Request-Id") != null
					? exchange.getRequest().getHeaders().getFirst("X-Request-Id")
					: exchange.getRequest().getRemoteAddress() != null
							? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
							: "unknown");
			return redis.opsForValue().increment(key)
					.flatMap(count -> {
						if (count == 1) redis.expire(key, Duration.ofMinutes(1)).subscribe();
						return count <= limit
								? chain.filter(exchange)
								: Mono.fromRunnable(() -> {
									exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
									exchange.getResponse().getHeaders().add("Retry-After", "60");
								}).then(exchange.getResponse().setComplete());
					})
					.switchIfEmpty(chain.filter(exchange))
					.onErrorResume(e -> chain.filter(exchange));
		};
	}

	public static class Config {
		private int limit = 100;

		public int getLimit() { return limit; }

		public void setLimit(int limit) { this.limit = limit; }
	}
}
