package com.chat.chat_service.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record CreateGroupChatRequest(@NotNull UUID creatorId) {
}
