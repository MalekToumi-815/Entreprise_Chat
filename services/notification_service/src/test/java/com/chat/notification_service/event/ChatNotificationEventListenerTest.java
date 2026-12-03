package com.chat.notification_service.event;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;

import com.chat.notification_service.client.UserServiceClient;
import com.chat.notification_service.exception.UnsupportedChatEventTypeException;

class ChatNotificationEventListenerTest {

	private final UserServiceClient userServiceClient = mock(UserServiceClient.class);
	private final ChatNotificationEventListener listener = new ChatNotificationEventListener(userServiceClient);

	@ParameterizedTest
	@MethodSource("supportedEventTypes")
	void acceptsSupportedEventTypes(String eventType) {
		ChatNotificationEvent event = event();
		when(userServiceClient.getMail(event.recipientUserId())).thenReturn("recipient@example.test");

		assertThatCode(() -> listener.consume(event, eventType)).doesNotThrowAnyException();

		verify(userServiceClient).getMail(event.recipientUserId());
	}

	@Test
	void rejectsMissingOrUnsupportedEventTypesWithoutRequeue() {
		assertThatThrownBy(() -> listener.consume(event(), null))
				.isInstanceOf(UnsupportedChatEventTypeException.class);
		assertThatThrownBy(() -> listener.consume(event(), "user.unknown"))
				.isInstanceOf(UnsupportedChatEventTypeException.class);

		verifyNoInteractions(userServiceClient);
	}

	private static Stream<String> supportedEventTypes() {
		return Stream.of(
				ChatNotificationEvent.USER_INVITED,
				ChatNotificationEvent.USER_KICKED,
				ChatNotificationEvent.USER_LEFT);
	}

	private ChatNotificationEvent event() {
		return new ChatNotificationEvent(
				UUID.randomUUID(),
				Instant.now(),
				UUID.randomUUID(),
				UUID.randomUUID(),
				UUID.randomUUID());
	}
}
