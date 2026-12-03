package com.chat.chat_service.event;

import java.time.Instant;
import java.util.UUID;

public record ChatNotificationEvent(
		UUID eventId,
		Instant occurredAt,
		UUID chatId,
		UUID actorUserId,
		UUID recipientUserId) {
}
