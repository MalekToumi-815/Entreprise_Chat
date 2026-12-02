package com.chat.chat_service.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record CreatePrivateChatRequest(
		@NotNull UUID creatorId,
		@NotNull UUID targetUserId) {
}
