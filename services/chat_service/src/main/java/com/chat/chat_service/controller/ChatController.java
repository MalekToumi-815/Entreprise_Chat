package com.chat.chat_service.controller;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.chat.chat_service.dto.ChatMemberResponse;
import com.chat.chat_service.dto.ChatResponse;
import com.chat.chat_service.dto.CreateGroupChatRequest;
import com.chat.chat_service.dto.CreatePrivateChatRequest;
import com.chat.chat_service.dto.InviteMembersRequest;
import com.chat.chat_service.dto.MessageResponse;
import com.chat.chat_service.dto.WriteMessageRequest;
import com.chat.chat_service.service.ChatService;

@RestController
@RequestMapping("/api/chats")
public class ChatController {

	private final ChatService chatService;

	public ChatController(ChatService chatService) {
		this.chatService = chatService;
	}

	@PostMapping("/groups")
	@ResponseStatus(HttpStatus.CREATED)
	public ChatResponse createGroup(@Valid @RequestBody CreateGroupChatRequest request) {
		return request.title() == null
				? chatService.createGroup(request.creatorId())
				: chatService.createGroup(request.creatorId(), request.title());
	}

	@PostMapping("/private")
	@ResponseStatus(HttpStatus.CREATED)
	public ChatResponse createPrivate(@Valid @RequestBody CreatePrivateChatRequest request) {
		return request.title() == null
				? chatService.createPrivate(request.creatorId(), request.targetUserId())
				: chatService.createPrivate(request.creatorId(), request.targetUserId(), request.title());
	}

	@GetMapping("/my")
	public List<ChatResponse> getMyChats(@RequestParam UUID userId) {
		return chatService.getMyChats(userId);
	}

	@GetMapping("/{chatId}/members")
	public Set<ChatMemberResponse> getMembers(
			@PathVariable UUID chatId,
			@RequestParam UUID requesterId) {
		return chatService.getMembers(requesterId, chatId);
	}

	@PostMapping("/{chatId}/members")
	public ChatResponse inviteMembers(
			@PathVariable UUID chatId,
			@Valid @RequestBody InviteMembersRequest request) {
		return chatService.inviteMembers(request.adminId(), chatId, request.userIds());
	}

	@DeleteMapping("/{chatId}/members/me")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void leaveChat(
			@PathVariable UUID chatId,
			@RequestParam UUID userId) {
		chatService.leaveChat(userId, chatId);
	}

	@DeleteMapping("/{chatId}/members/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void removeMember(
			@PathVariable UUID chatId,
			@PathVariable UUID userId,
			@RequestParam UUID adminId) {
		chatService.removeMember(adminId, chatId, userId);
	}

	@PostMapping("/{chatId}/messages")
	@ResponseStatus(HttpStatus.CREATED)
	public MessageResponse writeMessage(
			@PathVariable UUID chatId,
			@Valid @RequestBody WriteMessageRequest request) {
		return chatService.writeMessage(request.authorId(), chatId, request.content());
	}

	@GetMapping("/{chatId}/messages")
	public Page<MessageResponse> getMessages(
			@PathVariable UUID chatId,
			@RequestParam UUID requesterId,
			Pageable pageable) {
		return chatService.getMessages(requesterId, chatId, pageable);
	}
}
