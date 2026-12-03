package com.chat.auth_service.dto;

public record RefreshTokenResponse(
		String accessToken,

		String refreshToken,

		String tokenType,

		long accessTokenExpiresIn,

		long refreshTokenExpiresIn) {
}
