package com.chat.auth_service.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientResponseException;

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

	@Test
	void passesUserServiceErrorStatusBodyAndContentTypeThrough() {
		byte[] body = "{\"code\":\"DUPLICATE_EMAIL\"}".getBytes(StandardCharsets.UTF_8);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
		RestClientResponseException upstreamException = new RestClientResponseException(
				"Conflict",
				HttpStatus.CONFLICT,
				"Conflict",
				headers,
				body,
				StandardCharsets.UTF_8);

		ResponseEntity<byte[]> response = handler.handleUserService(new UserServiceException(upstreamException));

		assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
		assertEquals(MediaType.APPLICATION_PROBLEM_JSON, response.getHeaders().getContentType());
		assertArrayEquals(body, response.getBody());
	}

	@Test
	void mapsUnavailableUserServiceToServiceUnavailableProblem() {
		ProblemDetail problem = handler.handleUnavailableUserService(
				new UserServiceUnavailableException(new IllegalStateException()));

		assertProblem(problem, HttpStatus.SERVICE_UNAVAILABLE, "USER_SERVICE_UNAVAILABLE");
	}

	private void assertProblem(ProblemDetail problem, HttpStatus status, String code) {
		assertEquals(status.value(), problem.getStatus());
		assertEquals(code, problem.getProperties().get("code"));
	}
}
