package com.chat.auth_service;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Tag("spring-boot")
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:postgresql://localhost:5432/auth_service_test",
		"spring.datasource.username=test",
		"spring.datasource.password=test",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"jwt.secret=test-secret-key-with-at-least-32-bytes",
		"auth.jwt.issuer=auth_service_test",
		"auth.jwt.access-token-ttl=PT15M",
		"auth.jwt.refresh-token-ttl=PT24H",
		"user-service.base-url=http://localhost:8082"
})
@Testcontainers
class AuthServiceApplicationTests {

	@Container
	@ServiceConnection
	private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
			.withDatabaseName("auth_service_test")
			.withUsername("test")
			.withPassword("test");

	@Test
	void contextLoads() {
	}

}
