package com.chat.notification_service.event;

import java.time.Instant;
import java.util.UUID;

public record ChatNotificationEvent(
		UUID eventId,
		Instant occurredAt,
		UUID chatId,
		UUID actorUserId,
		UUID recipientUserId) {

	public static final String EVENT_TYPE_HEADER = "event.type";
	public static final String USER_INVITED = "user.invited";
	public static final String USER_KICKED = "user.kicked";
	public static final String USER_LEFT = "user.left";
}
