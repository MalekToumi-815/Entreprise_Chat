package com.chat.auth_service.exception;

/**
 * Signale un échec lors de la sauvegarde des identifiants après l'inscription.
 */
public class AuthCredentialsSaveException extends RuntimeException {

	public AuthCredentialsSaveException() {
		super("The authentication credentials could not be saved.");
	}

	public AuthCredentialsSaveException(Throwable cause) {
		super("The authentication credentials could not be saved.", cause);
	}
}
