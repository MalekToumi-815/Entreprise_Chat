package com.chat.notification_service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import com.chat.notification_service.client.UserServiceClient;
import com.chat.notification_service.config.RabbitMQConfiguration;
import com.chat.notification_service.exception.RecipientUserLookupException;
import com.chat.notification_service.exception.UnsupportedChatEventTypeException;

@Component
public class ChatNotificationEventListener {

	private static final Logger log = LoggerFactory.getLogger(ChatNotificationEventListener.class);

	private final UserServiceClient userServiceClient;

	public ChatNotificationEventListener(UserServiceClient userServiceClient) {
		this.userServiceClient = userServiceClient;
	}

	@RabbitListener(queues = RabbitMQConfiguration.CHAT_EVENTS_QUEUE)
	public void consume(
			ChatNotificationEvent event,
			@Header(name = ChatNotificationEvent.EVENT_TYPE_HEADER, required = false) String eventType) {
		String notificationType = switch (eventType == null ? "" : eventType) {
			case ChatNotificationEvent.USER_INVITED -> "invitation";
			case ChatNotificationEvent.USER_KICKED -> "removal";
			case ChatNotificationEvent.USER_LEFT -> "leave";
			default -> {
				log.warn("Unsupported chat notification event eventId={} eventType={}",
						event.eventId(), eventType);
				throw new UnsupportedChatEventTypeException(eventType);
			}
		};

		log.info("Processing {} notification event eventId={} chatId={} recipientUserId={}",
				notificationType, event.eventId(), event.chatId(), event.recipientUserId());
		try {
			userServiceClient.getMail(event.recipientUserId());
		} catch (RecipientUserLookupException exception) {
			log.error("Failed to resolve notification recipient eventId={} recipientUserId={}",
					event.eventId(), event.recipientUserId(), exception);
			throw exception;
		}
		log.info("Simulated {} notification email eventId={} chatId={} recipientUserId={}",
				notificationType, event.eventId(), event.chatId(), event.recipientUserId());
	}
}
