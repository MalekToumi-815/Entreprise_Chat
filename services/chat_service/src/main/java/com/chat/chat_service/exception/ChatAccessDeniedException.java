package com.chat.chat_service.exception;

public class ChatAccessDeniedException extends RuntimeException {

	public ChatAccessDeniedException() {
		super("You are not allowed to perform this action in the chat.");
	}
}
