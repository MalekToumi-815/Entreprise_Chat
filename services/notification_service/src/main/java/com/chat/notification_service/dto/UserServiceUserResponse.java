package com.chat.notification_service.dto;

import java.util.UUID;

public record UserServiceUserResponse(UUID id, String nickname, String mail) {
}
