package com.chat.auth_service.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import com.chat.auth_service.entity.Auth;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class AuthRepositoryTest {

	@Container
	@ServiceConnection
	private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
			.withDatabaseName("auth_service_test")
			.withUsername("test")
			.withPassword("test");

	@Autowired
	private AuthRepository authRepository;

	@Test
	void savesAndFindsCredentialsByCaseInsensitiveEmail() {
		UUID userId = UUID.fromString("6b92422e-5ceb-4e98-8e74-a4d25ab4beba");
		Auth savedAuth = authRepository.saveAndFlush(
				new Auth(userId, "Test.User@example.com", "encoded-password"));

		assertThat(savedAuth.getId()).isEqualTo(userId);
		assertThat(savedAuth.getEmail()).isEqualTo("test.user@example.com");
		assertThat(authRepository.findByEmailIgnoreCase("TEST.USER@EXAMPLE.COM"))
				.hasValueSatisfying(auth -> assertThat(auth.getPasswordHash()).isEqualTo("encoded-password"));
		assertThat(authRepository.existsByEmailIgnoreCase("TEST.USER@EXAMPLE.COM")).isTrue();
		assertThat(authRepository.existsByEmailIgnoreCase("missing@example.com")).isFalse();
	}
}
