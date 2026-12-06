package com.chat.chat_service.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class ChatEntityTest {

	@Test
	void storesAndTrimsChatTitle() {
		Chat chat = new Chat(Chat.Type.GROUP, UUID.randomUUID(), "  Engineering  ");

		assertThat(chat.getTitle()).isEqualTo("Engineering");
	}

	@Test
	void keepsOnlyOneUserEntryForEachUserId() {
		Chat chat = new Chat(Chat.Type.PRIVATE, UUID.randomUUID());
		UUID userId = UUID.randomUUID();

		assertThat(chat.addUser(new ChatUser(userId, "first-nickname"))).isTrue();
		assertThat(chat.addUser(new ChatUser(userId, "updated-nickname"))).isFalse();
		assertThat(chat.getUsers()).hasSize(1);
	}

	@Test
	void associatesAddedMessageWithChat() {
		Chat chat = new Chat(Chat.Type.GROUP, UUID.randomUUID());
		Message message = new Message(UUID.randomUUID(), chat, "Hello");

		chat.addMessage(message);

		assertThat(chat.getMessages()).containsExactly(message);
		assertThat(message.getChat()).isSameAs(chat);
	}
}
