package com.chat.chat_service.service;

import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.chat.chat_service.entity.UserChat;
import com.chat.chat_service.event.UserEvent;
import com.chat.chat_service.repository.UserChatRepository;

@Service
public class UserChatService {

	private static final Logger log = LoggerFactory.getLogger(UserChatService.class);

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

		Optional<UserChat> existingUser = userChatRepository.findById(event.userId());
		UserChat userChat = existingUser.orElseGet(() -> new UserChat(event.userId(), event.nickname()));
		userChat.setNickname(event.nickname());
		userChatRepository.save(userChat);
		log.info("User chat profile {} userId={}", existingUser.isPresent() ? "updated" : "created", event.userId());
	}
}
