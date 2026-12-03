package com.chat.notification_service.exception;

import java.util.UUID;

public class RecipientUserLookupException extends RuntimeException {

	public RecipientUserLookupException(UUID recipientUserId, Throwable cause) {
		super("Failed to look up notification recipient: " + recipientUserId, cause);
	}
}
