package com.chat.chat_service.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.annotation.DirtiesContext;

import com.chat.chat_service.entity.Chat;
import com.chat.chat_service.entity.Message;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Testcontainers
class MessageRepositoryTest {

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
	void findsMessagesByChatInPagesOfTwenty() {
		Chat chat = new Chat(Chat.Type.PRIVATE, UUID.randomUUID());
		IntStream.range(0, 25)
				.mapToObj(index -> new Message(UUID.randomUUID(), chat, "Message " + index))
				.forEach(chat::addMessage);
		Chat otherChat = new Chat(Chat.Type.GROUP, UUID.randomUUID());
		otherChat.addMessage(new Message(UUID.randomUUID(), otherChat, "Other chat message"));

		chatRepository.saveAllAndFlush(List.of(chat, otherChat));

		Sort messageOrder = Sort.by(Sort.Direction.DESC, "date").and(Sort.by("id"));
		PageRequest firstPageRequest = PageRequest.of(0, 20, messageOrder);
		PageRequest secondPageRequest = PageRequest.of(1, 20, messageOrder);
		Page<Message> firstPage = messageRepository.findByChatId(chat.getId(), firstPageRequest);
		Page<Message> secondPage = messageRepository.findByChatId(chat.getId(), secondPageRequest);

		assertThat(firstPage.getTotalElements()).isEqualTo(25);
		assertThat(firstPage.getContent()).hasSize(20);
		assertThat(secondPage.getContent()).hasSize(5);
		assertThat(firstPage.getContent()).extracting(Message::getChat)
				.allSatisfy(foundChat -> assertThat(foundChat.getId()).isEqualTo(chat.getId()));
		assertThat(firstPage.getContent()).extracting(Message::getId)
				.doesNotContainAnyElementsOf(secondPage.getContent().stream().map(Message::getId).toList());
	}
}
