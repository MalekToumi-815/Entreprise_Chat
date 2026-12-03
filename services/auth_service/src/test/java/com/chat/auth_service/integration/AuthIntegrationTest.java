package com.chat.auth_service.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import com.chat.auth_service.dto.LoginRequest;
import com.chat.auth_service.dto.LoginResponse;
import com.chat.auth_service.dto.RefreshTokenRequest;
import com.chat.auth_service.dto.RefreshTokenResponse;
import com.chat.auth_service.dto.ValidateTokenRequest;
import com.chat.auth_service.dto.ValidateTokenResponse;
import com.chat.auth_service.repository.AuthRepository;
import com.chat.auth_service.service.AuthService;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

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
class AuthIntegrationTest {

	private static final UUID USER_ID = UUID.fromString("6b92422e-5ceb-4e98-8e74-a4d25ab4beba");

	@Container
	@ServiceConnection
	private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
			.withDatabaseName("auth_service_test")
			.withUsername("test")
			.withPassword("test");

	@Autowired
	private AuthService authService;

	@Autowired
	private AuthRepository authRepository;

	@BeforeEach
	void clearCredentials() {
		authRepository.deleteAll();
	}

	@Test
	void storesCredentialsLogsInAndRefreshesTokensUsingPostgres() {
		authService.saveCredentials(USER_ID, "alice@example.com", "password123");

		LoginResponse login = authService.login(new LoginRequest("ALICE@example.com", "password123"));

		assertThat(login.userId()).isEqualTo(USER_ID);
		assertThat(login.accessToken()).isNotBlank();
		assertThat(login.refreshToken()).isNotBlank();
		assertThat(authRepository.findByEmailIgnoreCase("alice@example.com"))
				.hasValueSatisfying(auth -> assertThat(auth.getPasswordHash()).isNotEqualTo("password123"));

		ValidateTokenResponse validation = authService.validateAccessToken(
				new ValidateTokenRequest(login.accessToken()));

		assertThat(validation.email()).isEqualTo("alice@example.com");

		RefreshTokenResponse refreshed = authService.refresh(new RefreshTokenRequest(login.refreshToken()));
		assertThat(refreshed.accessToken()).isNotEqualTo(login.accessToken());
		assertThat(refreshed.refreshToken()).isNotEqualTo(login.refreshToken());
	}
}
