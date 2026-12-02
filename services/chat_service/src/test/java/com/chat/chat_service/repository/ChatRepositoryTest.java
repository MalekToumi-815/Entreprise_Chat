package com.chat.chat_service.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import com.chat.chat_service.entity.Chat;
import com.chat.chat_service.entity.ChatUser;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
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

	@Test
	void findsOnlyChatsContainingUserId() {
		UUID userId = UUID.randomUUID();
		Chat privateChat = new Chat(Chat.Type.PRIVATE);
		privateChat.addUser(new ChatUser(userId, "alice"));
		privateChat.addUser(new ChatUser(UUID.randomUUID(), "bob"));

		Chat publicChat = new Chat(Chat.Type.PUBLIC);
		publicChat.addUser(new ChatUser(userId, "alice"));

		Chat otherChat = new Chat(Chat.Type.PRIVATE);
		otherChat.addUser(new ChatUser(UUID.randomUUID(), "carol"));

		chatRepository.saveAllAndFlush(List.of(privateChat, publicChat, otherChat));

		assertThat(chatRepository.findAllByUserId(userId))
				.extracting(Chat::getId)
				.containsExactlyInAnyOrder(privateChat.getId(), publicChat.getId());
		assertThat(chatRepository.findAllByUserId(UUID.randomUUID())).isEmpty();
	}
}
