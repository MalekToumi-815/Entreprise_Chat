package com.chat.chat_service.dto;

import java.util.Set;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record InviteMembersRequest(
		@NotNull UUID adminId,
		@NotEmpty Set<UUID> userIds) {
}
