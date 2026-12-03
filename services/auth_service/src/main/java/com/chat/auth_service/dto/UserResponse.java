package com.chat.auth_service.dto;

import java.util.UUID;

public record UserResponse(UUID id, String nickname, String mail) {
}
