package com.sabya.map.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ApiKeyAuthGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

	private static final Set<String> VALID_KEYS = Set.of("test-key-123", "dev-key");

	@Value("${gateway.api-key-required:false}")
	private boolean apiKeyRequired;

	public ApiKeyAuthGatewayFilterFactory() {
		super(Object.class);
	}

	@Override
	public GatewayFilter apply(Object config) {
		return (exchange, chain) -> {
			if (!apiKeyRequired) return chain.filter(exchange);
			String path = exchange.getRequest().getPath().value();
			if (path.startsWith("/tiles/") || path.startsWith("/styles/")) return chain.filter(exchange);
			String apiKey = exchange.getRequest().getHeaders().getFirst("X-API-Key");
			if (apiKey == null) {
				String auth = exchange.getRequest().getHeaders().getFirst("Authorization");
				if (auth != null && auth.startsWith("ApiKey ")) {
					apiKey = auth.substring(7);
				}
			}
			if (apiKey == null || !VALID_KEYS.contains(apiKey)) {
				exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
				return exchange.getResponse().setComplete();
			}
			return chain.filter(exchange);
		};
	}
}
