package com.chat.user_service.event;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.chat.user_service.config.RabbitMQConfiguration;

@Component
public class UserEventPublisher {

	public static final String EVENT_TYPE_HEADER = "event.type";
	public static final String ADD_EVENT_TYPE = "add";
	public static final String UPDATE_EVENT_TYPE = "update";

	private final RabbitTemplate rabbitTemplate;

	public UserEventPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	public void publish(UserEvent event, String eventType) {
		Runnable sendMessage = () -> rabbitTemplate.convertAndSend(
				RabbitMQConfiguration.USER_QUEUE,
				event,
				message -> {
					message.getMessageProperties().setHeader(EVENT_TYPE_HEADER, eventType);
					return message;
				});
		//makes sure no message is sent unless the transaction(add,update) is committed successfully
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
