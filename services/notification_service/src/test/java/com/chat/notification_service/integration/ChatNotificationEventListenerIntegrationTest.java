package com.chat.notification_service.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.rabbitmq.RabbitMQContainer;

import com.chat.notification_service.client.UserServiceClient;
import com.chat.notification_service.config.RabbitMQConfiguration;
import com.chat.notification_service.event.ChatNotificationEvent;

@SpringBootTest(properties = {
		"spring.rabbitmq.host=localhost",
		"spring.rabbitmq.port=5672",
		"spring.rabbitmq.username=guest",
		"spring.rabbitmq.password=guest"
})
@Testcontainers
class ChatNotificationEventListenerIntegrationTest {

	private static final BlockingQueue<UUID> USER_SERVICE_LOOKUPS = new LinkedBlockingQueue<>();

	@Container
	@ServiceConnection
	private static final RabbitMQContainer RABBITMQ = new RabbitMQContainer("rabbitmq:3.13-alpine");

	@Autowired
	private RabbitTemplate rabbitTemplate;

	@MockitoBean
	private UserServiceClient userServiceClient;

	@Test
	void consumesChatEventAndLooksUpRecipientThroughUserService() throws InterruptedException {
		UUID recipientUserId = UUID.randomUUID();
		when(userServiceClient.getMail(any(UUID.class))).thenAnswer(invocation -> {
			USER_SERVICE_LOOKUPS.add(invocation.getArgument(0));
			return "mock-user@example.test";
		});

		ChatNotificationEvent event = new ChatNotificationEvent(
				UUID.randomUUID(),
				Instant.now(),
				UUID.randomUUID(),
				UUID.randomUUID(),
				recipientUserId);

		rabbitTemplate.convertAndSend(
				RabbitMQConfiguration.CHAT_EVENTS_QUEUE,
				event,
				message -> {
					message.getMessageProperties().setHeader(
							ChatNotificationEvent.EVENT_TYPE_HEADER,
							ChatNotificationEvent.USER_INVITED);
					return message;
				});

		assertThat(USER_SERVICE_LOOKUPS.poll(10, TimeUnit.SECONDS)).isEqualTo(recipientUserId);
	}
}
