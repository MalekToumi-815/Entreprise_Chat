package com.chat.chat_service.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreatePrivateChatRequest(
		@NotNull UUID creatorId,
		@NotNull UUID targetUserId,
		@Size(max = 100) String title) {

	public CreatePrivateChatRequest(UUID creatorId, UUID targetUserId) {
		this(creatorId, targetUserId, null);
	}
}
