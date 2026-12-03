package com.chat.chat_service.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;

import com.chat.chat_service.service.ChatService;

class ChatWebSocketChannelInterceptorTest {

	private final ChatService chatService = mock(ChatService.class);
	private final ChatWebSocketChannelInterceptor interceptor = new ChatWebSocketChannelInterceptor(chatService);
	private final MessageChannel channel = mock(MessageChannel.class);

	@Test
	void permitsChatMembersToSubscribeToTheirChatTopic() {
		UUID userId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		Message<byte[]> message = subscription(userId, "/topic/chats/" + chatId);
		when(chatService.isMember(userId, chatId)).thenReturn(true);

		assertThat(interceptor.preSend(message, channel)).isSameAs(message);
	}

	@Test
	void rejectsNonMembersAndClientPublishes() {
		UUID userId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		when(chatService.isMember(userId, chatId)).thenReturn(false);

		assertThatThrownBy(() -> interceptor.preSend(
				subscription(userId, "/topic/chats/" + chatId), channel))
				.isInstanceOf(MessageDeliveryException.class);

		StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
		accessor.setDestination("/topic/chats/" + chatId);
		Message<byte[]> clientPublish = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
		assertThatThrownBy(() -> interceptor.preSend(clientPublish, channel))
				.isInstanceOf(MessageDeliveryException.class);
	}

	private Message<byte[]> subscription(UUID userId, String destination) {
		StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
		accessor.setDestination(destination);
		accessor.setUser(() -> userId.toString());
		return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
	}
}
