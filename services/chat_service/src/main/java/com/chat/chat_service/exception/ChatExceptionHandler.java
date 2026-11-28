package com.chat.chat_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ChatExceptionHandler {

	@ExceptionHandler(InvalidChatRequestException.class)
	public ProblemDetail handleInvalidChatRequest(InvalidChatRequestException exception) {
		return problem(HttpStatus.BAD_REQUEST, "Invalid chat request", exception.getMessage(), "INVALID_CHAT_REQUEST");
	}

	@ExceptionHandler(UserNotFoundException.class)
	public ProblemDetail handleUserNotFound(UserNotFoundException exception) {
		return problem(HttpStatus.NOT_FOUND, "User not found", exception.getMessage(), "USER_NOT_FOUND");
	}

	@ExceptionHandler(ChatNotFoundException.class)
	public ProblemDetail handleChatNotFound(ChatNotFoundException exception) {
		return problem(HttpStatus.NOT_FOUND, "Chat not found", exception.getMessage(), "CHAT_NOT_FOUND");
	}

	@ExceptionHandler(ChatAccessDeniedException.class)
	public ProblemDetail handleChatAccessDenied(ChatAccessDeniedException exception) {
		return problem(HttpStatus.FORBIDDEN, "Chat access denied", exception.getMessage(), "CHAT_ACCESS_DENIED");
	}

	@ExceptionHandler(SelfInvitationNotAllowedException.class)
	public ProblemDetail handleSelfInvitation(SelfInvitationNotAllowedException exception) {
		return problem(HttpStatus.BAD_REQUEST, "Self-invitation not allowed", exception.getMessage(),
				"SELF_INVITATION_NOT_ALLOWED");
	}

	@ExceptionHandler(AlreadyGroupMemberException.class)
	public ProblemDetail handleAlreadyGroupMember(AlreadyGroupMemberException exception) {
		return problem(HttpStatus.CONFLICT, "User is already a group member", exception.getMessage(),
				"ALREADY_GROUP_MEMBER");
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
