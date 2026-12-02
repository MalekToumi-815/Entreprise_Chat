package com.chat.chat_service.event;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import com.chat.chat_service.config.RabbitMQConfiguration;
import com.chat.chat_service.service.UserChatService;

@Component
public class UserEventListener {

	public static final String EVENT_TYPE_HEADER = "event.type";
	public static final String ADD_EVENT_TYPE = "add";
	public static final String UPDATE_EVENT_TYPE = "update";

	private final UserChatService userChatService;

	public UserEventListener(UserChatService userChatService) {
		this.userChatService = userChatService;
	}

	@RabbitListener(queues = RabbitMQConfiguration.USER_QUEUE)
	public void consumeUserEvent(
			UserEvent event,
			@Header(name = EVENT_TYPE_HEADER, required = false) String eventType) {
		if (!ADD_EVENT_TYPE.equals(eventType) && !UPDATE_EVENT_TYPE.equals(eventType)) {
			throw new IllegalArgumentException("Unsupported user event type: " + eventType);
		}
		userChatService.applyUserEvent(event);
	}
}
