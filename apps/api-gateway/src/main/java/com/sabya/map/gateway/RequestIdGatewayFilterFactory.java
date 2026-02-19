package com.sabya.map.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
public class RequestIdGatewayFilterFactory extends AbstractGatewayFilterFactory<Object> {

	@Override
	public GatewayFilter apply(Object config) {
		return (exchange, chain) -> {
			final String requestId = exchange.getRequest().getHeaders().getFirst("X-Request-ID") != null
					? exchange.getRequest().getHeaders().getFirst("X-Request-ID")
					: UUID.randomUUID().toString();
			ServerHttpRequest request = exchange.getRequest()
					.mutate()
					.header("X-Request-ID", requestId)
					.build();
			return chain.filter(exchange.mutate().request(request).build())
					.then(Mono.fromRunnable(() ->
							exchange.getResponse().getHeaders().add("X-Request-ID", requestId)));
		};
	}
}
