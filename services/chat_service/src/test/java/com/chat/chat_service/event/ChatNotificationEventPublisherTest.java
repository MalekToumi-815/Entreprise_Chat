package com.chat.chat_service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.chat.chat_service.config.RabbitMQConfiguration;

class ChatNotificationEventPublisherTest {

	private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
	private final ChatNotificationEventPublisher publisher = new ChatNotificationEventPublisher(rabbitTemplate);

	@Test
	void publishesNotificationAfterTransactionCommit() {
		UUID chatId = UUID.randomUUID();
		UUID actorId = UUID.randomUUID();
		UUID recipientId = UUID.randomUUID();
		TransactionSynchronizationManager.initSynchronization();
		TransactionSynchronizationManager.setActualTransactionActive(true);

		try {
			publisher.publish(chatId, actorId, recipientId, ChatNotificationEventPublisher.USER_INVITED);
			verifyNoInteractions(rabbitTemplate);

			TransactionSynchronizationManager.getSynchronizations()
					.forEach(synchronization -> synchronization.afterCommit());

			org.mockito.ArgumentCaptor<ChatNotificationEvent> eventCaptor =
					org.mockito.ArgumentCaptor.forClass(ChatNotificationEvent.class);
			org.mockito.ArgumentCaptor<MessagePostProcessor> processorCaptor =
					org.mockito.ArgumentCaptor.forClass(MessagePostProcessor.class);
			verify(rabbitTemplate).convertAndSend(
					eq(RabbitMQConfiguration.CHAT_EVENTS_QUEUE),
					eventCaptor.capture(),
					processorCaptor.capture());

			ChatNotificationEvent event = eventCaptor.getValue();
			assertThat(event.chatId()).isEqualTo(chatId);
			assertThat(event.actorUserId()).isEqualTo(actorId);
			assertThat(event.recipientUserId()).isEqualTo(recipientId);
			assertThat(event.eventId()).isNotNull();
			assertThat(event.occurredAt()).isNotNull();

			Message message = processorCaptor.getValue()
					.postProcessMessage(new Message(new byte[0], new MessageProperties()));
			assertThat(message.getMessageProperties().getHeaders())
					.containsEntry(
							ChatNotificationEventPublisher.EVENT_TYPE_HEADER,
							ChatNotificationEventPublisher.USER_INVITED);
		} finally {
			TransactionSynchronizationManager.clearSynchronization();
			TransactionSynchronizationManager.setActualTransactionActive(false);
		}
	}
}
