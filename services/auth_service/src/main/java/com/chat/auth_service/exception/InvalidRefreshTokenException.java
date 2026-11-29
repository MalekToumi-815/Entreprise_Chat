package com.chat.auth_service.exception;

/**
 * Signale qu'un refresh token est invalide ou expiré.
 */
public class InvalidRefreshTokenException extends RuntimeException {

	public InvalidRefreshTokenException() {
		super("The refresh token is invalid or expired.");
	}
}
