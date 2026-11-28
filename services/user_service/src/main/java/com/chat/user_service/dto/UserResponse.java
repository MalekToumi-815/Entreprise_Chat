package com.chat.user_service.dto;

import java.util.UUID;

import com.chat.user_service.entity.User;

public record UserResponse(UUID id, String nickname, String mail) {

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getNickname(), user.getMail());
	}
}
