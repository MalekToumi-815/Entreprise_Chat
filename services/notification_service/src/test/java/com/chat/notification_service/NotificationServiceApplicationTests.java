package com.chat.notification_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.rabbitmq.RabbitMQContainer;

@SpringBootTest(properties = {
		"spring.rabbitmq.host=localhost",
		"spring.rabbitmq.port=5672",
		"spring.rabbitmq.username=guest",
		"spring.rabbitmq.password=guest",
		"user-service.base-url=http://localhost:8082",
		"internal.shared-secret=test-internal-shared-secret"
})
class NotificationServiceApplicationTests {
	
	@Container
	@ServiceConnection
	private static final RabbitMQContainer RABBITMQ = new RabbitMQContainer("rabbitmq:3.13-alpine");

	@Test
	void contextLoads() {
	}

}
