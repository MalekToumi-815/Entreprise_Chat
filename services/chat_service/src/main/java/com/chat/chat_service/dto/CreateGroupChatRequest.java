package com.chat.chat_service.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateGroupChatRequest(
		@NotNull UUID creatorId,
		@Size(max = 100) String title) {

	public CreateGroupChatRequest(UUID creatorId) {
		this(creatorId, null);
	}
}
