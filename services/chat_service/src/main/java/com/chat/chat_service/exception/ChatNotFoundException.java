package com.chat.chat_service.exception;

public class ChatNotFoundException extends RuntimeException {

	public ChatNotFoundException() {
		super("The requested chat was not found.");
	}
}
