package com.chat.user_service.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;

import com.chat.user_service.config.RabbitMQConfiguration;
import com.chat.user_service.event.UserEvent;
import com.chat.user_service.event.UserEventPublisher;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(
		classes = UserEventPublisherIntegrationTest.RabbitTestApplication.class,
		properties = {
				"spring.rabbitmq.host=localhost",
				"spring.rabbitmq.port=5672",
				"spring.rabbitmq.username=guest",
				"spring.rabbitmq.password=guest"
		})
@Testcontainers
class UserEventPublisherIntegrationTest {

	@Container
	@ServiceConnection
	private static final RabbitMQContainer RABBITMQ = new RabbitMQContainer("rabbitmq:3.13-alpine");

	private final RabbitAdmin rabbitAdmin;
	private final RabbitTemplate rabbitTemplate;
	private final UserEventPublisher userEventPublisher;
	private final Queue userEventsQueue;
	private final ObjectMapper objectMapper;

	@Autowired
	UserEventPublisherIntegrationTest(
			RabbitAdmin rabbitAdmin,
			RabbitTemplate rabbitTemplate,
			UserEventPublisher userEventPublisher,
			Queue userEventsQueue,
			ObjectMapper objectMapper) {
		this.rabbitAdmin = rabbitAdmin;
		this.rabbitTemplate = rabbitTemplate;
		this.userEventPublisher = userEventPublisher;
		this.userEventsQueue = userEventsQueue;
		this.objectMapper = objectMapper;
	}

	@Test
	void publishesAddedAndUpdatedEventsToTheSameQueue() throws JacksonException {
		rabbitAdmin.declareQueue(userEventsQueue);
		UserEvent added = event("added-user");
		UserEvent updated = event("updated-user");

		userEventPublisher.publish(added, UserEventPublisher.ADD_EVENT_TYPE);
		userEventPublisher.publish(updated, UserEventPublisher.UPDATE_EVENT_TYPE);

		assertPublishedEvent(added, UserEventPublisher.ADD_EVENT_TYPE);
		assertPublishedEvent(updated, UserEventPublisher.UPDATE_EVENT_TYPE);
	}

	private UserEvent event(String nickname) {
		return new UserEvent(
				UUID.randomUUID(),
				Instant.now(),
				UUID.randomUUID(),
				nickname,
				nickname + "@example.com");
	}

	private void assertPublishedEvent(UserEvent expected, String eventType) throws JacksonException {
		Message message = rabbitTemplate.receive(userEventsQueue.getName(), 5000);
		assertThat(message).isNotNull();
		assertThat(message.getMessageProperties().getHeaders())
				.containsEntry(UserEventPublisher.EVENT_TYPE_HEADER, eventType);

		String json = new String(message.getBody(), StandardCharsets.UTF_8);
		assertThat(json).doesNotContain("password");
		assertThat(objectMapper.readValue(message.getBody(), UserEvent.class)).isEqualTo(expected);
	}

	@SpringBootConfiguration
	@EnableAutoConfiguration(excludeName = {
			"org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
			"org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration"
	})
	@Import({ RabbitMQConfiguration.class, UserEventPublisher.class })
	static class RabbitTestApplication {
	}
}
