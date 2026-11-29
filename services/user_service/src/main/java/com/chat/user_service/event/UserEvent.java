package com.chat.user_service.event;

import java.time.Instant;
import java.util.UUID;

import com.chat.user_service.entity.User;

public record UserEvent(
		UUID eventId,
		Instant occurredAt,
		UUID userId,
		String nickname,
		String mail) {

	public static UserEvent from(User user) {
		return new UserEvent(
				UUID.randomUUID(),
				Instant.now(),
				user.getId(),
				user.getNickname(),
				user.getMail());
	}
}
