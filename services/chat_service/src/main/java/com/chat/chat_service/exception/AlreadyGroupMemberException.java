package com.chat.chat_service.exception;

public class AlreadyGroupMemberException extends RuntimeException {

	public AlreadyGroupMemberException() {
		super("The user is already a member of this group.");
	}
}
