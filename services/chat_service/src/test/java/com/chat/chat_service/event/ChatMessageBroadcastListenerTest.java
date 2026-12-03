package com.chat.chat_service.event;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.chat.chat_service.dto.MessageResponse;

class ChatMessageBroadcastListenerTest {

	private final SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
	private final ChatMessageBroadcastListener listener = new ChatMessageBroadcastListener(messagingTemplate);

	@Test
	void broadcastsMessageToItsChatTopic() {
		UUID chatId = UUID.randomUUID();
		MessageResponse message = new MessageResponse(
				UUID.randomUUID(), UUID.randomUUID(), "sender", chatId, "Hello", null);

		listener.broadcast(message);

		verify(messagingTemplate).convertAndSend("/topic/chats/" + chatId, message);
	}
}
