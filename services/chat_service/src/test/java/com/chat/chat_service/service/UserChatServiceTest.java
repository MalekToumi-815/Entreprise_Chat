package com.chat.chat_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.chat.chat_service.entity.UserChat;
import com.chat.chat_service.event.UserEvent;
import com.chat.chat_service.repository.UserChatRepository;

@ExtendWith(MockitoExtension.class)
class UserChatServiceTest {

	@Mock
	private UserChatRepository userChatRepository;

	@InjectMocks
	private UserChatService userChatService;

	@Test
	void createsProjectionFromUserEvent() {
		UUID userId = UUID.randomUUID();
		when(userChatRepository.findById(userId)).thenReturn(Optional.empty());
		when(userChatRepository.save(any(UserChat.class))).thenAnswer(invocation -> invocation.getArgument(0));

		userChatService.applyUserEvent(event(userId, "alice"));

		ArgumentCaptor<UserChat> userChatCaptor = ArgumentCaptor.forClass(UserChat.class);
		verify(userChatRepository).save(userChatCaptor.capture());
		assertThat(userChatCaptor.getValue().getId()).isEqualTo(userId);
		assertThat(userChatCaptor.getValue().getNickname()).isEqualTo("alice");
	}

	@Test
	void updatesExistingProjectionFromUserEvent() {
		UUID userId = UUID.randomUUID();
		UserChat userChat = new UserChat(userId, "old-name");
		when(userChatRepository.findById(userId)).thenReturn(Optional.of(userChat));
		when(userChatRepository.save(any(UserChat.class))).thenAnswer(invocation -> invocation.getArgument(0));

		userChatService.applyUserEvent(event(userId, "new-name"));

		assertThat(userChat.getNickname()).isEqualTo("new-name");
		verify(userChatRepository).save(userChat);
	}

	private UserEvent event(UUID userId, String nickname) {
		return new UserEvent(UUID.randomUUID(), Instant.now(), userId, nickname, nickname + "@example.com");
	}
}
