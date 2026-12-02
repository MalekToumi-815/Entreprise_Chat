package com.chat.chat_service.dto;

import java.util.UUID;

import com.chat.chat_service.entity.Chat;

public record ChatResponse(UUID id, Chat.Type type, UUID adminId) {

	public static ChatResponse from(Chat chat) {
		return new ChatResponse(chat.getId(), chat.getType(), chat.getAdminId());
	}
}
