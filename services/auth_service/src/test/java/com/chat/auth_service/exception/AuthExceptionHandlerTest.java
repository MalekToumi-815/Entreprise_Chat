package com.chat.auth_service.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

class AuthExceptionHandlerTest {

	private final AuthExceptionHandler handler = new AuthExceptionHandler();

	@Test
	void mapsInvalidCredentialsToUnauthorizedProblem() {
		ProblemDetail problem = handler.handleInvalidCredentials(new InvalidCredentialsException());

		assertProblem(problem, HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
	}

	@Test
	void mapsInvalidRefreshTokenToUnauthorizedProblem() {
		ProblemDetail problem = handler.handleInvalidRefreshToken(new InvalidRefreshTokenException());

		assertProblem(problem, HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN");
	}

	@Test
	void mapsInvalidTokenToUnauthorizedProblem() {
		ProblemDetail problem = handler.handleTokenValidation(new TokenValidationException());

		assertProblem(problem, HttpStatus.UNAUTHORIZED, "INVALID_TOKEN");
	}

	@Test
	void mapsDuplicateEmailToConflictProblem() {
		ProblemDetail problem = handler.handleDuplicateEmail(new DuplicateEmailException());

		assertProblem(problem, HttpStatus.CONFLICT, "DUPLICATE_EMAIL");
	}

	@Test
	void mapsCredentialsSaveFailureToInternalServerErrorProblem() {
		ProblemDetail problem = handler.handleCredentialsSave(new AuthCredentialsSaveException());

		assertProblem(problem, HttpStatus.INTERNAL_SERVER_ERROR, "CREDENTIALS_SAVE_FAILED");
	}

	private void assertProblem(ProblemDetail problem, HttpStatus status, String code) {
		assertEquals(status.value(), problem.getStatus());
		assertEquals(code, problem.getProperties().get("code"));
	}
}
