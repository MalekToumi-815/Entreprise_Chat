package com.chat.chat_service.exception;

public class InvalidMessageException extends RuntimeException {

	public InvalidMessageException(String detail) {
		super(detail);
	}
}
