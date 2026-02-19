package com.sabya.map.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

	private final EtaWebSocketHandler etaHandler;

	public WebSocketConfig(EtaWebSocketHandler etaHandler) {
		this.etaHandler = etaHandler;
	}

	@Override
	public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
		registry.addHandler(etaHandler, "/ws/eta").setAllowedOrigins("*");
	}
}
