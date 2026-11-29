package com.chat.auth_service.exception;

/**
 * Signale qu'un compte d'authentification existe déjà pour cet email.
 */
public class DuplicateEmailException extends RuntimeException {

	public DuplicateEmailException() {
		super("An account with this email already exists.");
	}
}
