package com.chat.user_service.exception;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class UserExceptionHandler {

	@ExceptionHandler(UserNotFoundException.class)
	public ProblemDetail handleUserNotFound(UserNotFoundException exception) {
		return problem(HttpStatus.NOT_FOUND, "User not found", exception.getMessage(), "USER_NOT_FOUND");
	}

	@ExceptionHandler({DuplicateEmailException.class, DuplicateNicknameException.class})
	public ProblemDetail handleDuplicateUserData(RuntimeException exception) {
		String code = exception instanceof DuplicateEmailException
				? "DUPLICATE_EMAIL"
				: "DUPLICATE_NICKNAME";
		return problem(HttpStatus.CONFLICT, "Duplicate user data", exception.getMessage(), code);
	}

	@ExceptionHandler(InvalidUserDataException.class)
	public ProblemDetail handleInvalidUserData(InvalidUserDataException exception) {
		return problem(HttpStatus.BAD_REQUEST, "Invalid user data", exception.getMessage(), "INVALID_USER_DATA");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleRequestValidation(MethodArgumentNotValidException exception) {
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid user data",
				"One or more request fields are invalid.", "VALIDATION_FAILED");
		List<Map<String, String>> errors = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> Map.of(
						"field", error.getField(),
						"message", error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage()))
				.toList();
		problem.setProperty("errors", errors);
		return problem;
	}

	private ProblemDetail problem(HttpStatus status, String title, String detail, String code) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		problem.setProperty("code", code);
		return problem;
	}
}
