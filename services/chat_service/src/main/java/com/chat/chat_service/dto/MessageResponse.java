package com.chat.chat_service.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.chat.chat_service.entity.Message;

public record MessageResponse(
		UUID id,
		UUID authorId,
		String authorNickname,
		UUID chatId,
		String content,
		LocalDateTime date) {

	public static MessageResponse from(Message message, UUID chatId, String authorNickname) {
		return new MessageResponse(
				message.getId(),
				message.getAuthorId(),
				authorNickname,
				chatId,
				message.getContent(),
				message.getDate());
	}
}
