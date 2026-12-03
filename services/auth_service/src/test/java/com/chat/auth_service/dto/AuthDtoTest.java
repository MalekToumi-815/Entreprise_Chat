package com.chat.auth_service.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AuthDtoTest {

	private static final UUID USER_ID = UUID.fromString("6b92422e-5ceb-4e98-8e74-a4d25ab4beba");

	private static ValidatorFactory validatorFactory;
	private static Validator validator;
	private static final ObjectMapper objectMapper = JsonMapper.builder()
			.propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
			.build();

	@BeforeAll
	static void setUpValidator() {
		validatorFactory = Validation.buildDefaultValidatorFactory();
		validator = validatorFactory.getValidator();
	}

	@AfterAll
	static void closeValidatorFactory() {
		validatorFactory.close();
	}

	@Test
	void acceptsValidAuthRequests() {
		assertTrue(validator.validate(new LoginRequest("user@example.com", "password123")).isEmpty());
		assertTrue(validator.validate(new ValidateTokenRequest("access-token")).isEmpty());
		assertTrue(validator.validate(new RefreshTokenRequest("refresh-token")).isEmpty());
	}

	@Test
	void rejectsMalformedLoginEmailAndBlankPassword() {
		Set<String> fields = fields(validator.validate(new LoginRequest("not-an-email", " ")));

		assertEquals(Set.of("email", "password"), fields);
	}

	@Test
	void rejectsMissingTokens() {
		assertEquals(Set.of("accessToken"), fields(validator.validate(new ValidateTokenRequest(" "))));
		assertEquals(Set.of("refreshToken"), fields(validator.validate(new RefreshTokenRequest(" "))));
	}

	@Test
	void serializesLoginAndRefreshResponsesWithExpectedFields() throws Exception {
		String loginJson = objectMapper.writeValueAsString(
				new LoginResponse("access", "refresh", "bearer", 900, 86_400, USER_ID));
		String refreshJson = objectMapper.writeValueAsString(
				new RefreshTokenResponse("new-access", "new-refresh", "bearer", 900, 86_400));

		assertTrue(loginJson.contains("\"access_token\":\"access\""));
		assertTrue(loginJson.contains("\"refresh_token\":\"refresh\""));
		assertTrue(loginJson.contains("\"token_type\":\"bearer\""));
		assertTrue(loginJson.contains("\"access_token_expires_in\":900"));
		assertTrue(loginJson.contains("\"refresh_token_expires_in\":86400"));
		assertTrue(loginJson.contains("\"user_id\":\"" + USER_ID + "\""));
		assertFalse(loginJson.contains("\"email\""));
		assertTrue(refreshJson.contains("\"access_token\":\"new-access\""));
		assertTrue(refreshJson.contains("\"refresh_token\":\"new-refresh\""));
		assertTrue(refreshJson.contains("\"token_type\":\"bearer\""));
		assertTrue(refreshJson.contains("\"access_token_expires_in\":900"));
		assertTrue(refreshJson.contains("\"refresh_token_expires_in\":86400"));
	}

	@Test
	void readsSnakeCaseTokenRequestsAndWritesIdentityResponse() throws Exception {
		ValidateTokenRequest request = objectMapper.readValue(
				"{\"access_token\":\"access\"}", ValidateTokenRequest.class);
		String responseJson = objectMapper.writeValueAsString(new ValidateTokenResponse(
				"user@example.com"));

		assertEquals("access", request.accessToken());
		assertTrue(responseJson.contains("\"email\":\"user@example.com\""));
		assertFalse(responseJson.contains("\"user_id\""));
	}

	private Set<String> fields(Set<? extends ConstraintViolation<?>> violations) {
		return violations.stream()
				.map(violation -> violation.getPropertyPath().toString())
				.collect(Collectors.toSet());
	}
}
