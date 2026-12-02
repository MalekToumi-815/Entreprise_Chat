package com.chat.chat_service.service;

import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.chat.chat_service.entity.UserChat;
import com.chat.chat_service.event.UserEvent;
import com.chat.chat_service.repository.UserChatRepository;

@Service
public class UserChatService {

	private final UserChatRepository userChatRepository;

	public UserChatService(UserChatRepository userChatRepository) {
		this.userChatRepository = userChatRepository;
	}

	@Transactional
	public void applyUserEvent(UserEvent event) {
		Objects.requireNonNull(event, "User event is required.");
		Objects.requireNonNull(event.userId(), "User id is required.");
		if (event.nickname() == null || event.nickname().isBlank()) {
			throw new IllegalArgumentException("Nickname is required.");
		}

		UserChat userChat = userChatRepository.findById(event.userId())
				.orElseGet(() -> new UserChat(event.userId(), event.nickname()));
		userChat.setNickname(event.nickname());
		userChatRepository.save(userChat);
	}
}
