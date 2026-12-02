package com.chat.auth_service.exception;

public class UserServiceUnavailableException extends RuntimeException {

	public UserServiceUnavailableException(Throwable cause) {
		super("The user service is unavailable.", cause);
	}
}
