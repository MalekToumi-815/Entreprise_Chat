package com.chat.auth_service.dto;

import java.util.UUID;

public record ValidateTokenResponse(UUID userId) {
}
