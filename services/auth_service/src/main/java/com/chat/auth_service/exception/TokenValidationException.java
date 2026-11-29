package com.chat.auth_service.exception;

/**
 * Signale qu'un token d'authentification n'a pas pu être validé.
 */
public class TokenValidationException extends RuntimeException {

	public TokenValidationException() {
		super("The authentication token is invalid or expired.");
	}
}
