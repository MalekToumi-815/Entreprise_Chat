package com.chat.auth_service.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Convertit les erreurs d'authentification en réponses HTTP standardisées.
 */
@RestControllerAdvice
public class AuthExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(AuthExceptionHandler.class);

	@ExceptionHandler(InvalidCredentialsException.class)
	public ProblemDetail handleInvalidCredentials(InvalidCredentialsException exception) {
		return problem(HttpStatus.UNAUTHORIZED, "Login failed", exception.getMessage(), "INVALID_CREDENTIALS");
	}

	@ExceptionHandler(InvalidRefreshTokenException.class)
	public ProblemDetail handleInvalidRefreshToken(InvalidRefreshTokenException exception) {
		return problem(HttpStatus.UNAUTHORIZED, "Refresh token rejected", exception.getMessage(),
				"INVALID_REFRESH_TOKEN");
	}

	@ExceptionHandler(TokenValidationException.class)
	public ProblemDetail handleTokenValidation(TokenValidationException exception) {
		return problem(HttpStatus.UNAUTHORIZED, "Token validation failed", exception.getMessage(), "INVALID_TOKEN");
	}

	@ExceptionHandler(DuplicateEmailException.class)
	public ProblemDetail handleDuplicateEmail(DuplicateEmailException exception) {
		return problem(HttpStatus.CONFLICT, "Email already registered", exception.getMessage(), "DUPLICATE_EMAIL");
	}

	@ExceptionHandler(AuthCredentialsSaveException.class)
	public ProblemDetail handleCredentialsSave(AuthCredentialsSaveException exception) {
		log.error("Failed to save authentication credentials", exception);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Credentials could not be saved", exception.getMessage(),
				"CREDENTIALS_SAVE_FAILED");
	}

	@ExceptionHandler(UserServiceException.class)
	public ResponseEntity<byte[]> handleUserService(UserServiceException exception) {
		if (exception.getStatus().is5xxServerError()) {
			log.error("User service returned status {}", exception.getStatus().value(), exception);
		} else if (exception.getStatus().is4xxClientError()) {
			log.warn("Signup rejected by user service with status {}", exception.getStatus().value());
		}
		HttpHeaders headers = new HttpHeaders();
		if (exception.getContentType() != null) {
			headers.setContentType(exception.getContentType());
		}
		return new ResponseEntity<>(exception.getResponseBody(), headers, exception.getStatus());
	}

	@ExceptionHandler(UserServiceUnavailableException.class)
	public ProblemDetail handleUnavailableUserService(UserServiceUnavailableException exception) {
		log.error("User service unavailable during signup", exception);
		return problem(HttpStatus.SERVICE_UNAVAILABLE, "User service unavailable", exception.getMessage(),
				"USER_SERVICE_UNAVAILABLE");
	}

	private ProblemDetail problem(HttpStatus status, String title, String detail, String code) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		problem.setProperty("code", code);
		return problem;
	}
}
