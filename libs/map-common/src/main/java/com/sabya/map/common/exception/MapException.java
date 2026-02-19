package com.sabya.map.common.exception;


public class MapException extends RuntimeException {

	public MapException(String message) {
		super(message);
	}

	public MapException(String message, Throwable cause) {
		super(message, cause);
	}
}
