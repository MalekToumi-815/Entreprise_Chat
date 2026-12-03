package com.chat.auth_service.dto;

import jakarta.validation.constraints.NotBlank;

public record ValidateTokenRequest(@NotBlank String accessToken) {
}
