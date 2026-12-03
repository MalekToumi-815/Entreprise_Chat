package com.chat.chat_service.event;

import java.time.Instant;
import java.util.UUID;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.chat.chat_service.config.RabbitMQConfiguration;

@Component
public class ChatNotificationEventPublisher {

	public static final String EVENT_TYPE_HEADER = "event.type";
	public static final String USER_INVITED = "user.invited";
	public static final String USER_KICKED = "user.kicked";
	public static final String USER_LEFT = "user.left";

	private final RabbitTemplate rabbitTemplate;

	public ChatNotificationEventPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	public void publish(UUID chatId, UUID actorUserId, UUID recipientUserId, String eventType) {
		ChatNotificationEvent event = new ChatNotificationEvent(
				UUID.randomUUID(),
				Instant.now(),
				chatId,
				actorUserId,
				recipientUserId);
		Runnable sendMessage = () -> rabbitTemplate.convertAndSend(
				RabbitMQConfiguration.CHAT_EVENTS_QUEUE,
				event,
				message -> {
					message.getMessageProperties().setHeader(EVENT_TYPE_HEADER, eventType);
					return message;
				});

		if (TransactionSynchronizationManager.isSynchronizationActive()
				&& TransactionSynchronizationManager.isActualTransactionActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					sendMessage.run();
				}
			});
			return;
		}

		sendMessage.run();
	}
}
