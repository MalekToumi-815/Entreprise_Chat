package com.chat.user_service.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

class UserExceptionHandlerTest {

	private final UserExceptionHandler handler = new UserExceptionHandler();

	@Test
	void mapsMissingUserToNotFoundProblem() {
		ProblemDetail problem = handler.handleUserNotFound(new UserNotFoundException());

		assertEquals(HttpStatus.NOT_FOUND.value(), problem.getStatus());
		assertEquals("USER_NOT_FOUND", problem.getProperties().get("code"));
	}

	@Test
	void mapsDuplicateEmailToConflictProblem() {
		ProblemDetail problem = handler.handleDuplicateUserData(new DuplicateEmailException());

		assertEquals(HttpStatus.CONFLICT.value(), problem.getStatus());
		assertEquals("DUPLICATE_EMAIL", problem.getProperties().get("code"));
	}

	@Test
	void mapsDuplicateNicknameToConflictProblem() {
		ProblemDetail problem = handler.handleDuplicateUserData(new DuplicateNicknameException());

		assertEquals(HttpStatus.CONFLICT.value(), problem.getStatus());
		assertEquals("DUPLICATE_NICKNAME", problem.getProperties().get("code"));
	}

	@Test
	void mapsInvalidUserDataToBadRequestProblem() {
		ProblemDetail problem = handler.handleInvalidUserData(new InvalidUserDataException("Email is invalid."));

		assertEquals(HttpStatus.BAD_REQUEST.value(), problem.getStatus());
		assertEquals("INVALID_USER_DATA", problem.getProperties().get("code"));
		assertEquals("Email is invalid.", problem.getDetail());
	}
}
