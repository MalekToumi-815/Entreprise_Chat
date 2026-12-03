package com.chat.chat_service.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.chat.chat_service.dto.ChatMemberResponse;
import com.chat.chat_service.dto.ChatResponse;
import com.chat.chat_service.dto.MessageResponse;
import com.chat.chat_service.entity.Chat;
import com.chat.chat_service.entity.ChatUser;
import com.chat.chat_service.entity.Message;
import com.chat.chat_service.entity.UserChat;
import com.chat.chat_service.event.ChatNotificationEventPublisher;
import com.chat.chat_service.exception.ChatAccessDeniedException;
import com.chat.chat_service.exception.ChatMemberNotFoundException;
import com.chat.chat_service.exception.ChatNotFoundException;
import com.chat.chat_service.exception.InvalidChatRequestException;
import com.chat.chat_service.exception.InvalidMessageException;
import com.chat.chat_service.exception.PrivateChatMembershipChangeNotAllowedException;
import com.chat.chat_service.exception.SelfInvitationNotAllowedException;
import com.chat.chat_service.exception.UserNotFoundException;
import com.chat.chat_service.repository.ChatRepository;
import com.chat.chat_service.repository.MessageRepository;
import com.chat.chat_service.repository.UserChatRepository;

@Service
@Transactional
public class ChatService {

	private static final int MESSAGE_PAGE_SIZE = 20;

	private final ChatRepository chatRepository;
	private final MessageRepository messageRepository;
	private final UserChatRepository userChatRepository;
	private final ApplicationEventPublisher eventPublisher;
	private final ChatNotificationEventPublisher chatEventPublisher;

	public ChatService(
			ChatRepository chatRepository,
			MessageRepository messageRepository,
			UserChatRepository userChatRepository,
			ApplicationEventPublisher eventPublisher,
			ChatNotificationEventPublisher chatEventPublisher) {
		this.chatRepository = chatRepository;
		this.messageRepository = messageRepository;
		this.userChatRepository = userChatRepository;
		this.eventPublisher = eventPublisher;
		this.chatEventPublisher = chatEventPublisher;
	}

	public ChatResponse createGroup(UUID creatorId) {
		UserChat creator = findUser(creatorId);
		Chat chat = new Chat(Chat.Type.GROUP, creatorId);
		chat.addUser(new ChatUser(creator.getId(), creator.getNickname()));
		return ChatResponse.from(chatRepository.save(chat));
	}

	public ChatResponse createPrivate(UUID creatorId, UUID targetUserId) {
		if (creatorId != null && creatorId.equals(targetUserId)) {
			throw new InvalidChatRequestException("You cannot create a private chat with yourself.");
		}

		UserChat creator = findUser(creatorId);
		UserChat target = findUser(targetUserId);
		Chat chat = new Chat(Chat.Type.PRIVATE, creatorId);
		chat.addUser(new ChatUser(creator.getId(), creator.getNickname()));
		chat.addUser(new ChatUser(target.getId(), target.getNickname()));
		return ChatResponse.from(chatRepository.save(chat));
	}

	@Transactional(readOnly = true)
	public List<ChatResponse> getMyChats(UUID userId) {
		findUser(userId);
		return chatRepository.findAllByUserId(userId).stream()
				.map(ChatResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public Set<ChatMemberResponse> getMembers(UUID requesterId, UUID chatId) {
		Chat chat = findChat(chatId);
		requireMember(chat, requesterId);
		return chat.getUsers().stream()
				.map(ChatMemberResponse::from)
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
	}

	public ChatResponse inviteMembers(UUID adminId, UUID chatId, Set<UUID> userIds) {
		Chat chat = findChat(chatId);
		requireGroup(chat);
		requireAdmin(chat, adminId);
		if (userIds == null || userIds.isEmpty()) {
			throw new InvalidChatRequestException("At least one user must be invited.");
		}

		for (UUID userId : userIds) {
			if (userId == null) {
				throw new InvalidChatRequestException("User id is required.");
			}
			if (adminId.equals(userId)) {
				throw new SelfInvitationNotAllowedException();
			}

			UserChat user = findUser(userId);
			if (chat.addUser(new ChatUser(user.getId(), user.getNickname()))) {
				chatEventPublisher.publish(
						chatId,
						adminId,
						user.getId(),
						ChatNotificationEventPublisher.USER_INVITED);
			}
		}
		return ChatResponse.from(chat);
	}

	public MessageResponse writeMessage(UUID authorId, UUID chatId, String content) {
		if (content == null || content.isBlank()) {
			throw new InvalidMessageException("Message cannot be blank.");
		}
		Chat chat = findChat(chatId);
		requireMember(chat, authorId);
		Message message = new Message(authorId, chat, content);
		chat.addMessage(message);
		String authorNickname = findMember(chat, authorId).getNickname();
		MessageResponse response = MessageResponse.from(messageRepository.save(message), chat.getId(), authorNickname);
		eventPublisher.publishEvent(response);
		return response;
	}

	@Transactional(readOnly = true)
	public boolean isMember(UUID userId, UUID chatId) {
		if (userId == null || chatId == null) {
			return false;
		}
		return chatRepository.findById(chatId)
				.map(chat -> chat.getUsers().stream().anyMatch(member -> member.getId().equals(userId)))
				.orElse(false);
	}

	@Transactional(readOnly = true)
	public Page<MessageResponse> getMessages(UUID requesterId, UUID chatId, Pageable pageable) {
		Chat chat = findChat(chatId);
		requireMember(chat, requesterId);
		if (pageable == null || pageable.isUnpaged()) {
			throw new InvalidChatRequestException("A paginated message request is required.");
		}

		int pageSize = Math.min(pageable.getPageSize(), MESSAGE_PAGE_SIZE);
		Sort sort = pageable.getSort().isSorted()
				? pageable.getSort()
				: Sort.by(Sort.Direction.DESC, "date");
		if (sort.getOrderFor("id") == null) {
			sort = sort.and(Sort.by("id"));
		}
		Pageable limitedPageable = PageRequest.of(pageable.getPageNumber(), pageSize, sort);
		Page<Message> messages = messageRepository.findByChatId(chat.getId(), limitedPageable);
		Set<UUID> authorIds = messages.getContent().stream()
				.map(Message::getAuthorId)
				.collect(java.util.stream.Collectors.toSet());
		Map<UUID, String> nicknamesByAuthorId = new HashMap<>();
		for (ChatUser member : chat.getUsers()) {
			nicknamesByAuthorId.putIfAbsent(member.getId(), member.getNickname());
		}
		for (UserChat author : userChatRepository.findAllById(authorIds)) {
			nicknamesByAuthorId.putIfAbsent(author.getId(), author.getNickname());
		}
		return messages.map(message -> MessageResponse.from(
				message,
				chat.getId(),
				nicknamesByAuthorId.get(message.getAuthorId())));
	}

	public void leaveChat(UUID userId, UUID chatId) {
		Chat chat = findChat(chatId);
		requireGroup(chat);
		ChatUser member = findMember(chat, userId);
		removeGroupMember(chat, member);
		chatEventPublisher.publish(
				chatId,
				userId,
				userId,
				ChatNotificationEventPublisher.USER_LEFT);
	}

	public void removeMember(UUID adminId, UUID chatId, UUID userId) {
		Chat chat = findChat(chatId);
		requireGroup(chat);
		requireAdmin(chat, adminId);
		ChatUser member = chat.getUsers().stream()
				.filter(chatUser -> chatUser.getId().equals(userId))
				.findFirst()
				.orElseThrow(ChatMemberNotFoundException::new);
		removeGroupMember(chat, member);
		chatEventPublisher.publish(
				chatId,
				adminId,
				userId,
				ChatNotificationEventPublisher.USER_KICKED);
	}

	private Chat findChat(UUID chatId) {
		if (chatId == null) {
			throw new InvalidChatRequestException("Chat id is required.");
		}
		return chatRepository.findById(chatId).orElseThrow(ChatNotFoundException::new);
	}

	private UserChat findUser(UUID userId) {
		if (userId == null) {
			throw new InvalidChatRequestException("User id is required.");
		}
		return userChatRepository.findById(userId).orElseThrow(UserNotFoundException::new);
	}

	private void requireGroup(Chat chat) {
		if (chat.getType() != Chat.Type.GROUP) {
			throw new PrivateChatMembershipChangeNotAllowedException();
		}
	}

	private void requireAdmin(Chat chat, UUID userId) {
		requireMember(chat, userId);
		if (!chat.getAdminId().equals(userId)) {
			throw new ChatAccessDeniedException();
		}
	}

	private void requireMember(Chat chat, UUID userId) {
		if (userId == null || chat.getUsers().stream().noneMatch(member -> member.getId().equals(userId))) {
			throw new ChatAccessDeniedException();
		}
	}

	private ChatUser findMember(Chat chat, UUID userId) {
		if (userId == null) {
			throw new ChatAccessDeniedException();
		}
		return chat.getUsers().stream()
				.filter(member -> member.getId().equals(userId))
				.findFirst()
				.orElseThrow(ChatAccessDeniedException::new);
	}

	private void removeGroupMember(Chat chat, ChatUser member) {
		chat.removeUser(member);
		if (chat.getUsers().isEmpty()) {
			chatRepository.delete(chat);
			return;
		}
		if (chat.getAdminId().equals(member.getId())) {
			UUID nextAdminId = chat.getUsers().stream()
					.map(ChatUser::getId)
					.min(Comparator.naturalOrder())
					.orElseThrow();
			chat.setAdminId(nextAdminId);
		}
	}
}
