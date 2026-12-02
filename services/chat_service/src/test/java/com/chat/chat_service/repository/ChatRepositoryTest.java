package com.chat.chat_service.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.annotation.DirtiesContext;

import com.chat.chat_service.entity.Chat;
import com.chat.chat_service.entity.ChatUser;
import com.chat.chat_service.entity.Message;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Testcontainers
class ChatRepositoryTest {

	@ServiceConnection
	@Container
	private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
			.withDatabaseName("chat_service_test")
			.withUsername("test")
			.withPassword("test");

	@Autowired
	private ChatRepository chatRepository;

	@Autowired
	private MessageRepository messageRepository;

	@Test
	void findsOnlyChatsContainingUserId() {
		UUID userId = UUID.randomUUID();
		Chat privateChat = new Chat(Chat.Type.PRIVATE, userId);
		privateChat.addUser(new ChatUser(userId, "alice"));
		privateChat.addUser(new ChatUser(UUID.randomUUID(), "bob"));

		Chat groupChat = new Chat(Chat.Type.GROUP, userId);
		groupChat.addUser(new ChatUser(userId, "alice"));

		UUID otherAdminId = UUID.randomUUID();
		Chat otherChat = new Chat(Chat.Type.PRIVATE, otherAdminId);
		otherChat.addUser(new ChatUser(otherAdminId, "carol"));

		chatRepository.saveAllAndFlush(List.of(privateChat, groupChat, otherChat));

		assertThat(chatRepository.findAllByUserId(userId))
				.extracting(Chat::getId)
				.containsExactlyInAnyOrder(privateChat.getId(), groupChat.getId());
		assertThat(chatRepository.findAllByUserId(UUID.randomUUID())).isEmpty();
		assertThat(chatRepository.findById(privateChat.getId()))
				.hasValueSatisfying(chat -> assertThat(chat.getAdminId()).isEqualTo(userId));
	}

	@Test
	void deletingGroupAlsoDeletesItsMessages() {
		UUID adminId = UUID.randomUUID();
		Chat groupChat = new Chat(Chat.Type.GROUP, adminId);
		groupChat.addUser(new ChatUser(adminId, "admin"));
		groupChat.addMessage(new Message(adminId, groupChat, "Will be deleted"));
		Chat savedChat = chatRepository.saveAndFlush(groupChat);

		chatRepository.delete(savedChat);
		chatRepository.flush();

		assertThat(chatRepository.findById(savedChat.getId())).isEmpty();
		assertThat(messageRepository.findByChatId(savedChat.getId(), PageRequest.of(0, 20)))
				.isEmpty();
	}
}
