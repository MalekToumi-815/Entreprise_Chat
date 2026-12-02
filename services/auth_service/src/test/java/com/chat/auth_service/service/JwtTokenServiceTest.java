package com.chat.auth_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.chat.auth_service.exception.InvalidRefreshTokenException;
import com.chat.auth_service.exception.TokenValidationException;

class JwtTokenServiceTest {

	private final JwtTokenService jwtTokenService = new JwtTokenService(
			"test-secret-key-with-at-least-32-bytes",
			Duration.ofMinutes(15),
			Duration.ofHours(24),
			"auth_service");

	@Test
	void issuesAndValidatesAccessAndRefreshTokensWithEmailClaim() {
		JwtTokenService.IssuedTokenPair tokens = jwtTokenService.issueTokenPair("User@Example.com");

		assertThat(jwtTokenService.validateAccessToken(tokens.accessToken())).isEqualTo("user@example.com");
		assertThat(jwtTokenService.validateRefreshToken(tokens.refreshToken())).isEqualTo("user@example.com");
		assertThat(jwtTokenService.accessTokenExpiresIn()).isEqualTo(900);
		assertThat(jwtTokenService.refreshTokenExpiresIn()).isEqualTo(86_400);
	}

	@Test
	void rejectsUsingRefreshTokenAsAccessTokenAndViceVersa() {
		JwtTokenService.IssuedTokenPair tokens = jwtTokenService.issueTokenPair("user@example.com");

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
