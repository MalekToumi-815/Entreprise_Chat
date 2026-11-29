package com.chat.auth_service.exception;

/**
 * Signale un échec de connexion dû à des identifiants invalides.
 */
public class InvalidCredentialsException extends RuntimeException {

	public InvalidCredentialsException() {
		super("The email or password is incorrect.");
	}
}
