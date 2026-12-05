package com.chat.chat_service.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.chat.chat_service.dto.ChatMemberResponse;
import com.chat.chat_service.dto.ChatResponse;
import com.chat.chat_service.dto.CreateGroupChatRequest;
import com.chat.chat_service.dto.CreatePrivateChatRequest;
import com.chat.chat_service.dto.InviteMembersRequest;
import com.chat.chat_service.dto.MessageResponse;
import com.chat.chat_service.dto.WriteMessageRequest;
import com.chat.chat_service.entity.Chat;
import com.chat.chat_service.exception.ChatExceptionHandler;
import com.chat.chat_service.exception.PrivateChatMembershipChangeNotAllowedException;
import com.chat.chat_service.service.ChatService;

@WebMvcTest(ChatController.class)
@Import(ChatExceptionHandler.class)
class ChatControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ChatService chatService;

	@Test
	void createsGroup() throws Exception {
		UUID creatorId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		when(chatService.createGroup(creatorId))
				.thenReturn(new ChatResponse(chatId, Chat.Type.GROUP, creatorId));

		performWithUserId(post("/api/chats/groups")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"creatorId":"%s"}
						""".formatted(creatorId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(chatId.toString()))
				.andExpect(jsonPath("$.type").value("GROUP"))
				.andExpect(jsonPath("$.adminId").value(creatorId.toString()));
	}

	@Test
	void createsPrivateChat() throws Exception {
		UUID creatorId = UUID.randomUUID();
		UUID targetId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		when(chatService.createPrivate(creatorId, targetId))
				.thenReturn(new ChatResponse(chatId, Chat.Type.PRIVATE, creatorId));

		performWithUserId(post("/api/chats/private")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"creatorId":"%s","targetUserId":"%s"}
						""".formatted(creatorId, targetId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(chatId.toString()))
				.andExpect(jsonPath("$.type").value("PRIVATE"));
	}

	@Test
	void getsMyChats() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		when(chatService.getMyChats(userId))
				.thenReturn(List.of(new ChatResponse(chatId, Chat.Type.GROUP, userId)));

		performWithUserId(get("/api/chats/my").param("userId", userId.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(chatId.toString()))
				.andExpect(jsonPath("$[0].adminId").value(userId.toString()));
	}

	@Test
	void getsChatMembers() throws Exception {
		UUID requesterId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		when(chatService.getMembers(requesterId, chatId))
				.thenReturn(Set.of(new ChatMemberResponse(requesterId, "alice")));

		performWithUserId(get("/api/chats/{chatId}/members", chatId)
				.param("requesterId", requesterId.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(requesterId.toString()))
				.andExpect(jsonPath("$[0].nickname").value("alice"));
	}

	@Test
	void invitesMembersToChat() throws Exception {
		UUID adminId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		when(chatService.inviteMembers(adminId, chatId, Set.of(memberId)))
				.thenReturn(new ChatResponse(chatId, Chat.Type.GROUP, adminId));

		performWithUserId(post("/api/chats/{chatId}/members", chatId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"adminId":"%s","userIds":["%s"]}
						""".formatted(adminId, memberId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(chatId.toString()))
				.andExpect(jsonPath("$.type").value("GROUP"));
	}

	@Test
	void leavesChat() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();

		performWithUserId(delete("/api/chats/{chatId}/members/me", chatId)
				.param("userId", userId.toString()))
				.andExpect(status().isNoContent());

		verify(chatService).leaveChat(userId, chatId);
	}

	@Test
	void removesMember() throws Exception {
		UUID adminId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();

		performWithUserId(delete("/api/chats/{chatId}/members/{userId}", chatId, memberId)
				.param("adminId", adminId.toString()))
				.andExpect(status().isNoContent());

		verify(chatService).removeMember(adminId, chatId, memberId);
	}

	@Test
	void writesMessage() throws Exception {
		UUID authorId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		UUID messageId = UUID.randomUUID();
		when(chatService.writeMessage(authorId, chatId, "Hello"))
				.thenReturn(new MessageResponse(messageId, authorId, "alice", chatId, "Hello", null));

		performWithUserId(post("/api/chats/{chatId}/messages", chatId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"authorId":"%s","content":"Hello"}
						""".formatted(authorId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(messageId.toString()))
				.andExpect(jsonPath("$.authorId").value(authorId.toString()))
				.andExpect(jsonPath("$.authorNickname").value("alice"))
				.andExpect(jsonPath("$.chatId").value(chatId.toString()))
				.andExpect(jsonPath("$.content").value("Hello"));
	}

	@Test
	void getsMessagesWithPagination() throws Exception {
		UUID requesterId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		UUID messageId = UUID.randomUUID();
		MessageResponse message = new MessageResponse(messageId, requesterId, "alice", chatId, "Hello", null);
		PageRequest pageable = PageRequest.of(1, 5);
		when(chatService.getMessages(eq(requesterId), eq(chatId), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(message), pageable, 6));

		performWithUserId(get("/api/chats/{chatId}/messages", chatId)
				.param("requesterId", requesterId.toString())
				.param("page", "1")
				.param("size", "5"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(messageId.toString()))
				.andExpect(jsonPath("$.content[0].chatId").value(chatId.toString()))
				.andExpect(jsonPath("$.number").value(1))
				.andExpect(jsonPath("$.size").value(5));
	}

	@Test
	void rejectsBlankMessageBeforeCallingService() throws Exception {
		performWithUserId(post("/api/chats/{chatId}/messages", UUID.randomUUID())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"authorId":"%s","content":" "}
						""".formatted(UUID.randomUUID())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

		verifyNoInteractions(chatService);
	}

	@Test
	void mapsPrivateChatMembershipError() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		doThrow(new PrivateChatMembershipChangeNotAllowedException())
				.when(chatService).leaveChat(userId, chatId);

		performWithUserId(delete("/api/chats/{chatId}/members/me", chatId)
				.param("userId", userId.toString()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("PRIVATE_CHAT_MEMBERSHIP_CHANGE_NOT_ALLOWED"));
	}

	private org.springframework.test.web.servlet.ResultActions performWithUserId(
			org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request) throws Exception {
		return mockMvc.perform(request
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.header("X_USER_ID", UUID.randomUUID().toString()));
	}

}
