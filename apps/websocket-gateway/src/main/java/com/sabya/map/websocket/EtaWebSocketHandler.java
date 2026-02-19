package com.sabya.map.websocket;

import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EtaWebSocketHandler extends TextWebSocketHandler {

	private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

	@Override
	public void afterConnectionEstablished(WebSocketSession session) {
		String tripId = getTripId(session);
		sessions.put(tripId != null ? tripId : session.getId(), session);
		scheduleEtaPush(session);
	}

	@Override
	protected void handleTextMessage(WebSocketSession session, TextMessage message) {

	}

	@Override
	public void afterConnectionClosed(WebSocketSession session, org.springframework.web.socket.CloseStatus status) {
		sessions.values().remove(session);
	}

	private String getTripId(WebSocketSession session) {
		String q = session.getUri() != null ? session.getUri().getQuery() : null;
		if (q != null && q.contains("trip_id=")) {
			for (String p : q.split("&")) {
				if (p.startsWith("trip_id=")) return p.substring(8);
			}
		}
		return null;
	}

	private void scheduleEtaPush(WebSocketSession session) {
		new Thread(() -> {
			for (int i = 0; i < 10 && session.isOpen(); i++) {
				try {
					Thread.sleep(10000);
					String json = "{\"eta\":\"10 min\",\"distance\":\"2.5 km\"}";
					session.sendMessage(new TextMessage(json));
				} catch (InterruptedException | IOException e) {
					break;
				}
			}
		}).start();
	}
}
