package com.chat.chat_service.exception;

public class SelfInvitationNotAllowedException extends RuntimeException {

	public SelfInvitationNotAllowedException() {
		super("You cannot invite yourself to a chat.");
	}
}
