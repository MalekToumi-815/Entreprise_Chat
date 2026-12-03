package com.chat.notification_service.exception;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;

public class UnsupportedChatEventTypeException extends AmqpRejectAndDontRequeueException {

	public UnsupportedChatEventTypeException(String eventType) {
		super("Unsupported or missing chat event type: " + eventType);
	}
}
