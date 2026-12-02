package com.chat.chat_service.event;

import java.time.Instant;
import java.util.UUID;

public record UserEvent(
		UUID eventId,
		Instant occurredAt,
		UUID userId,
		String nickname,
		String mail) {
}
