package com.chat.user_service.exception;

public class InvalidUserDataException extends RuntimeException {

	public InvalidUserDataException(String detail) {
		super(detail);
	}
}
