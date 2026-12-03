package com.chat.chat_service.event;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.chat.chat_service.dto.MessageResponse;

@Component
public class ChatMessageBroadcastListener {

	private final SimpMessagingTemplate messagingTemplate;

	public ChatMessageBroadcastListener(SimpMessagingTemplate messagingTemplate) {
		this.messagingTemplate = messagingTemplate;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void broadcast(MessageResponse message) {
		messagingTemplate.convertAndSend("/topic/chats/" + message.chatId(), message);
	}
}
