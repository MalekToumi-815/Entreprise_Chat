package com.chat.auth_service.dto;

public record LoginResponse(
		String accessToken,

		String refreshToken,

		String tokenType,

		long accessTokenExpiresIn,

		long refreshTokenExpiresIn,

		String email) {
}
