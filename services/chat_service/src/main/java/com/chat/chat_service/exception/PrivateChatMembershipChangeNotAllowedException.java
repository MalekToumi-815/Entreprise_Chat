package com.chat.chat_service.exception;

public class PrivateChatMembershipChangeNotAllowedException extends RuntimeException {

	public PrivateChatMembershipChangeNotAllowedException() {
		super("Private chat members cannot invite, remove, or leave members.");
	}
}
