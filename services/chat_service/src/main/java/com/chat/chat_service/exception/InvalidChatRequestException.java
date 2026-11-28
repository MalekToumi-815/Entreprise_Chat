package com.chat.chat_service.exception;

public class InvalidChatRequestException extends RuntimeException {

	public InvalidChatRequestException(String detail) {
		super(detail);
	}
}
