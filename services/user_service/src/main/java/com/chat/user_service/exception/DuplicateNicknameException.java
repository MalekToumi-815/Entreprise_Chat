package com.chat.user_service.exception;

public class DuplicateNicknameException extends RuntimeException {

	public DuplicateNicknameException() {
		super("A user with this nickname already exists.");
	}
}
