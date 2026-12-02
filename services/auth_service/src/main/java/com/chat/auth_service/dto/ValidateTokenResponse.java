package com.chat.auth_service.dto;

public record ValidateTokenResponse(boolean valid, String email) {
}
