package com.chat.chat_service.exception;

public class ChatMemberNotFoundException extends RuntimeException {

	public ChatMemberNotFoundException() {
		super("The user is not a member of this chat.");
	}
}
