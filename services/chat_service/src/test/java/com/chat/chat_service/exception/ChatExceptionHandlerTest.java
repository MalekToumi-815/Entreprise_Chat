package com.chat.chat_service.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

class ChatExceptionHandlerTest {

	private final ChatExceptionHandler handler = new ChatExceptionHandler();

	@Test
	void mapsInvalidChatRequestToBadRequestProblem() {
		assertProblem(handler.handleInvalidChatRequest(new InvalidChatRequestException("Group name is required.")),
				HttpStatus.BAD_REQUEST, "INVALID_CHAT_REQUEST");
	}

	@Test
	void mapsMissingUserToNotFoundProblem() {
		assertProblem(handler.handleUserNotFound(new UserNotFoundException()),
				HttpStatus.NOT_FOUND, "USER_NOT_FOUND");
	}

	@Test
	void mapsMissingChatToNotFoundProblem() {
		assertProblem(handler.handleChatNotFound(new ChatNotFoundException()),
				HttpStatus.NOT_FOUND, "CHAT_NOT_FOUND");
	}

	@Test
	void mapsMissingChatMemberToNotFoundProblem() {
		assertProblem(handler.handleChatMemberNotFound(new ChatMemberNotFoundException()),
				HttpStatus.NOT_FOUND, "CHAT_MEMBER_NOT_FOUND");
	}

	@Test
	void mapsChatAccessDeniedToForbiddenProblem() {
		assertProblem(handler.handleChatAccessDenied(new ChatAccessDeniedException()),
				HttpStatus.FORBIDDEN, "CHAT_ACCESS_DENIED");
	}

	@Test
	void mapsPrivateChatMembershipChangeToBadRequestProblem() {
		assertProblem(
				handler.handlePrivateChatMembershipChangeNotAllowed(
						new PrivateChatMembershipChangeNotAllowedException()),
				HttpStatus.BAD_REQUEST, "PRIVATE_CHAT_MEMBERSHIP_CHANGE_NOT_ALLOWED");
	}

	@Test
	void mapsSelfInvitationToBadRequestProblem() {
		assertProblem(handler.handleSelfInvitation(new SelfInvitationNotAllowedException()),
				HttpStatus.BAD_REQUEST, "SELF_INVITATION_NOT_ALLOWED");
	}

	@Test
	void mapsInvalidMessageToBadRequestProblem() {
		assertProblem(handler.handleInvalidMessage(new InvalidMessageException("Message cannot be blank.")),
				HttpStatus.BAD_REQUEST, "INVALID_MESSAGE");
	}

	private void assertProblem(ProblemDetail problem, HttpStatus status, String code) {
		assertEquals(status.value(), problem.getStatus());
		assertEquals(code, problem.getProperties().get("code"));
	}
}
