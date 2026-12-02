package com.chat.chat_service.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.annotation.DirtiesContext;

import com.chat.chat_service.config.RabbitMQConfiguration;
import com.chat.chat_service.event.UserEvent;
import com.chat.chat_service.event.UserEventListener;
import com.chat.chat_service.repository.UserChatRepository;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

@SpringBootTest(
		properties = {
				"spring.datasource.url=jdbc:postgresql://localhost:5432/chat_service_test",
				"spring.datasource.username=test",
				"spring.datasource.password=test",
				"spring.jpa.hibernate.ddl-auto=create-drop",
				"spring.rabbitmq.host=localhost",
				"spring.rabbitmq.port=5672",
				"spring.rabbitmq.username=guest",
				"spring.rabbitmq.password=guest"
		})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Testcontainers
class UserEventListenerIntegrationTest {

	@Container
	@ServiceConnection
	private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
			.withDatabaseName("chat_service_test")
			.withUsername("test")
			.withPassword("test");

	@Container
	@ServiceConnection
	private static final RabbitMQContainer RABBITMQ = new RabbitMQContainer("rabbitmq:3.13-alpine");

	@Autowired
	private RabbitAdmin rabbitAdmin;

	@Autowired
	private RabbitTemplate rabbitTemplate;

	@Autowired
	private Queue userEventsQueue;

	@Autowired
	private UserChatRepository userChatRepository;

	@Test
	void consumesAddedAndUpdatedUserEventsIntoLocalProjection() {
		rabbitAdmin.declareQueue(userEventsQueue);
		rabbitAdmin.purgeQueue(RabbitMQConfiguration.USER_QUEUE);
		UUID userId = UUID.randomUUID();

		publish(userId, "first-name", UserEventListener.ADD_EVENT_TYPE);
		await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
				assertNickname(userId, "first-name"));

		publish(userId, "updated-name", UserEventListener.UPDATE_EVENT_TYPE);
		await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
				assertNickname(userId, "updated-name"));

		assertThat(userChatRepository.count()).isEqualTo(1);
	}

	private void publish(UUID userId, String nickname, String eventType) {
		UserEvent event = new UserEvent(
				UUID.randomUUID(),
				Instant.now(),
				userId,
				nickname,
				nickname + "@example.com");
		rabbitTemplate.convertAndSend(
				RabbitMQConfiguration.USER_QUEUE,
				event,
				message -> {
					message.getMessageProperties().setHeader(UserEventListener.EVENT_TYPE_HEADER, eventType);
					message.getMessageProperties().setHeader(
							"__TypeId__",
							"com.chat.user_service.event.UserEvent");
					return message;
				});
	}

	private void assertNickname(UUID userId, String nickname) {
		assertThat(userChatRepository.findById(userId))
				.hasValueSatisfying(userChat -> assertThat(userChat.getNickname()).isEqualTo(nickname));
	}
}
