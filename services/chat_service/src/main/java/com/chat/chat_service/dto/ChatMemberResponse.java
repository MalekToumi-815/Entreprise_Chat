package com.chat.chat_service.dto;

import java.util.UUID;

import com.chat.chat_service.entity.ChatUser;

public record ChatMemberResponse(UUID id, String nickname) {

	public static ChatMemberResponse from(ChatUser member) {
		return new ChatMemberResponse(member.getId(), member.getNickname());
	}
}
