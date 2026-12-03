package com.chat.chat_service.config;

import java.util.UUID;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.chat.chat_service.service.ChatService;

@Component
public class ChatWebSocketChannelInterceptor implements ChannelInterceptor {

	private static final String CHAT_TOPIC_PREFIX = "/topic/chats/";

	private final ChatService chatService;

	public ChatWebSocketChannelInterceptor(ChatService chatService) {
		this.chatService = chatService;
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (accessor == null) {
			return message;
		}

		if (accessor.getCommand() == StompCommand.SEND) {
			throw new MessageDeliveryException("Client message publishing is disabled.");
		}
		if (accessor.getCommand() != StompCommand.SUBSCRIBE) {
			return message;
		}

		String destination = accessor.getDestination();
		if (destination == null || !destination.startsWith(CHAT_TOPIC_PREFIX)) {
			throw new MessageDeliveryException("Subscriptions must target a chat topic.");
		}

		UUID chatId;
		UUID userId;
		try {
			String chatIdValue = destination.substring(CHAT_TOPIC_PREFIX.length());
			if (chatIdValue.contains("/")) {
				throw new IllegalArgumentException("Invalid chat topic.");
			}
			chatId = UUID.fromString(chatIdValue);
			userId = UUID.fromString(accessor.getUser().getName());
		} catch (NullPointerException | IllegalArgumentException exception) {
			throw new MessageDeliveryException("Invalid chat subscription.");
		}

		if (!chatService.isMember(userId, chatId)) {
			throw new MessageDeliveryException("Only chat members may subscribe to this topic.");
		}
		return message;
	}
}
