package com.chat.chat_service.exception;

public class UserNotFoundException extends RuntimeException {

	public UserNotFoundException() {
		super("The requested user was not found.");
	}
}
