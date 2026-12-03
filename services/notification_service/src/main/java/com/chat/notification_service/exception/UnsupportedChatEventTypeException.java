package com.chat.notification_service.exception;

public class UnsupportedChatEventTypeException extends RuntimeException {

	public UnsupportedChatEventTypeException(String eventType) {
		super("Unsupported chat event type: " + eventType);
	}
}
