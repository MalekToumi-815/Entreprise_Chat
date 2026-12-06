package com.chat.chat_service.dto;

import java.util.UUID;

import com.chat.chat_service.entity.Chat;

public record ChatResponse(UUID id, Chat.Type type, UUID adminId, String title) {

	public ChatResponse(UUID id, Chat.Type type, UUID adminId) {
		this(id, type, adminId, type == Chat.Type.GROUP ? "Group chat" : "Private chat");
	}

	public static ChatResponse from(Chat chat) {
		return new ChatResponse(chat.getId(), chat.getType(), chat.getAdminId(), chat.getTitle());
	}
}
