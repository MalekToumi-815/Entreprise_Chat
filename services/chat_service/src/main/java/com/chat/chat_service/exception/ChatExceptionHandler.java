package com.chat.chat_service.exception;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ChatExceptionHandler {

	@ExceptionHandler(InvalidChatRequestException.class)
	public ProblemDetail handleInvalidChatRequest(InvalidChatRequestException exception) {
		return problem(HttpStatus.BAD_REQUEST, "Invalid chat request", exception.getMessage(), "INVALID_CHAT_REQUEST");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleRequestValidation(MethodArgumentNotValidException exception) {
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid chat request",
				"One or more request fields are invalid.", "VALIDATION_FAILED");
		List<Map<String, String>> errors = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> Map.of(
						"field", error.getField(),
						"message", error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage()))
				.toList();
		problem.setProperty("errors", errors);
		return problem;
	}

	@ExceptionHandler(UserNotFoundException.class)
	public ProblemDetail handleUserNotFound(UserNotFoundException exception) {
		return problem(HttpStatus.NOT_FOUND, "User not found", exception.getMessage(), "USER_NOT_FOUND");
	}

	@ExceptionHandler(ChatNotFoundException.class)
	public ProblemDetail handleChatNotFound(ChatNotFoundException exception) {
		return problem(HttpStatus.NOT_FOUND, "Chat not found", exception.getMessage(), "CHAT_NOT_FOUND");
	}

	@ExceptionHandler(ChatMemberNotFoundException.class)
	public ProblemDetail handleChatMemberNotFound(ChatMemberNotFoundException exception) {
		return problem(HttpStatus.NOT_FOUND, "Chat member not found", exception.getMessage(),
				"CHAT_MEMBER_NOT_FOUND");
	}

	@ExceptionHandler(ChatAccessDeniedException.class)
	public ProblemDetail handleChatAccessDenied(ChatAccessDeniedException exception) {
		return problem(HttpStatus.FORBIDDEN, "Chat access denied", exception.getMessage(), "CHAT_ACCESS_DENIED");
	}

	@ExceptionHandler(PrivateChatMembershipChangeNotAllowedException.class)
	public ProblemDetail handlePrivateChatMembershipChangeNotAllowed(
			PrivateChatMembershipChangeNotAllowedException exception) {
		return problem(HttpStatus.BAD_REQUEST, "Private chat membership cannot change",
				exception.getMessage(), "PRIVATE_CHAT_MEMBERSHIP_CHANGE_NOT_ALLOWED");
	}

	@ExceptionHandler(SelfInvitationNotAllowedException.class)
	public ProblemDetail handleSelfInvitation(SelfInvitationNotAllowedException exception) {
		return problem(HttpStatus.BAD_REQUEST, "Self-invitation not allowed", exception.getMessage(),
				"SELF_INVITATION_NOT_ALLOWED");
	}

	@ExceptionHandler(InvalidMessageException.class)
	public ProblemDetail handleInvalidMessage(InvalidMessageException exception) {
		return problem(HttpStatus.BAD_REQUEST, "Invalid message", exception.getMessage(), "INVALID_MESSAGE");
	}

	private ProblemDetail problem(HttpStatus status, String title, String detail, String code) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		problem.setProperty("code", code);
		return problem;
	}
}
