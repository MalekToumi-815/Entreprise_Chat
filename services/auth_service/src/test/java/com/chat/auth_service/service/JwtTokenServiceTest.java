package com.chat.auth_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.chat.auth_service.exception.InvalidRefreshTokenException;
import com.chat.auth_service.exception.TokenValidationException;

class JwtTokenServiceTest {

	private static final UUID USER_ID = UUID.fromString("6b92422e-5ceb-4e98-8e74-a4d25ab4beba");

	private final JwtTokenService jwtTokenService = new JwtTokenService(
			"test-secret-key-with-at-least-32-bytes",
			Duration.ofMinutes(15),
			Duration.ofHours(24),
			"auth_service");

	@Test
	void issuesAndValidatesAccessAndRefreshTokensWithUserIdClaim() {
		JwtTokenService.IssuedTokenPair tokens = jwtTokenService.issueTokenPair(USER_ID);

		assertThat(jwtTokenService.validateAccessToken(tokens.accessToken())).isEqualTo(USER_ID);
		assertThat(jwtTokenService.validateRefreshToken(tokens.refreshToken())).isEqualTo(USER_ID);
		String payload = new String(
				Base64.getUrlDecoder().decode(tokens.accessToken().split("\\.")[1]),
				StandardCharsets.UTF_8);
		assertThat(payload)
				.contains("\"sub\":\"" + USER_ID + "\"")
				.contains("\"user_id\":\"" + USER_ID + "\"")
				.doesNotContain("\"email\"");
		assertThat(jwtTokenService.accessTokenExpiresIn()).isEqualTo(900);
		assertThat(jwtTokenService.refreshTokenExpiresIn()).isEqualTo(86_400);
	}

	@Test
	void rejectsUsingRefreshTokenAsAccessTokenAndViceVersa() {
		JwtTokenService.IssuedTokenPair tokens = jwtTokenService.issueTokenPair(USER_ID);

		assertThatThrownBy(() -> jwtTokenService.validateAccessToken(tokens.refreshToken()))
				.isInstanceOf(TokenValidationException.class);
		assertThatThrownBy(() -> jwtTokenService.validateRefreshToken(tokens.accessToken()))
				.isInstanceOf(InvalidRefreshTokenException.class);
	}

	@Test
	void rejectsSigningKeysShorterThanHs256Requires() {
		assertThatThrownBy(() -> new JwtTokenService(
				"short", Duration.ofMinutes(15), Duration.ofHours(24), "auth_service"))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
