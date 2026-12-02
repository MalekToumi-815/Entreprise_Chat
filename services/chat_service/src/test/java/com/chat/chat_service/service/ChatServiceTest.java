package com.chat.chat_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.chat.chat_service.entity.Chat;
import com.chat.chat_service.entity.ChatUser;
import com.chat.chat_service.entity.Message;
import com.chat.chat_service.entity.UserChat;
import com.chat.chat_service.exception.ChatAccessDeniedException;
import com.chat.chat_service.exception.ChatMemberNotFoundException;
import com.chat.chat_service.exception.InvalidChatRequestException;
import com.chat.chat_service.exception.InvalidMessageException;
import com.chat.chat_service.exception.PrivateChatMembershipChangeNotAllowedException;
import com.chat.chat_service.exception.SelfInvitationNotAllowedException;
import com.chat.chat_service.repository.ChatRepository;
import com.chat.chat_service.repository.MessageRepository;
import com.chat.chat_service.repository.UserChatRepository;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

	@Mock
	private ChatRepository chatRepository;

	@Mock
	private MessageRepository messageRepository;

	@Mock
	private UserChatRepository userChatRepository;

	@InjectMocks
	private ChatService chatService;

	@Test
	void createsGroupWithCreatorAsAdminAndMember() {
		UUID creatorId = UUID.randomUUID();
		UserChat creator = user(creatorId, "creator");
		when(userChatRepository.findById(creatorId)).thenReturn(Optional.of(creator));
		when(chatRepository.save(any(Chat.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Chat chat = chatService.createGroup(creatorId);

		assertThat(chat.getType()).isEqualTo(Chat.Type.GROUP);
		assertThat(chat.getAdminId()).isEqualTo(creatorId);
		assertThat(chat.getUsers()).extracting(ChatUser::getId).containsExactly(creatorId);
	}

	@Test
	void createsPrivateChatWithBothUsersAsMembers() {
		UUID creatorId = UUID.randomUUID();
		UUID targetId = UUID.randomUUID();
		when(userChatRepository.findById(creatorId)).thenReturn(Optional.of(user(creatorId, "creator")));
		when(userChatRepository.findById(targetId)).thenReturn(Optional.of(user(targetId, "target")));
		when(chatRepository.save(any(Chat.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Chat chat = chatService.createPrivate(creatorId, targetId);

		assertThat(chat.getType()).isEqualTo(Chat.Type.PRIVATE);
		assertThat(chat.getAdminId()).isEqualTo(creatorId);
		assertThat(chat.getUsers()).extracting(ChatUser::getId).containsExactlyInAnyOrder(creatorId, targetId);
	}

	@Test
	void rejectsCreatingPrivateChatWithSelf() {
		UUID userId = UUID.randomUUID();

		assertThatThrownBy(() -> chatService.createPrivate(userId, userId))
				.isInstanceOf(InvalidChatRequestException.class);
		verifyNoInteractions(userChatRepository, chatRepository);
	}

	@Test
	void listsChatsForKnownUser() {
		UUID userId = UUID.randomUUID();
		Chat chat = group(userId, userId);
		when(userChatRepository.findById(userId)).thenReturn(Optional.of(user(userId, "member")));
		when(chatRepository.findAllByUserId(userId)).thenReturn(List.of(chat));

		assertThat(chatService.getMyChats(userId)).containsExactly(chat);
	}

	@Test
	void getsMembersOnlyForChatMembers() {
		UUID adminId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		Chat chat = group(adminId, adminId, memberId);
		when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

		assertThat(chatService.getMembers(memberId, chatId))
				.extracting(ChatUser::getId)
				.containsExactlyInAnyOrder(adminId, memberId);
		assertThatThrownBy(() -> chatService.getMembers(UUID.randomUUID(), chatId))
				.isInstanceOf(ChatAccessDeniedException.class);
	}

	@Test
	void duplicateInvitationsLeaveMembershipUnchanged() {
		UUID adminId = UUID.randomUUID();
		UUID newMemberId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		Chat chat = group(adminId, adminId);
		when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));
		when(userChatRepository.findById(newMemberId)).thenReturn(Optional.of(user(newMemberId, "invitee")));

		Chat updatedChat = chatService.inviteMembers(adminId, chatId, Set.of(newMemberId));

		assertThat(updatedChat.getUsers()).extracting(ChatUser::getId)
				.containsExactlyInAnyOrder(adminId, newMemberId);
		assertThat(chatService.inviteMembers(adminId, chatId, Set.of(newMemberId)).getUsers())
				.hasSize(2);
	}

	@Test
	void onlyGroupAdminCanInviteAndCannotInviteThemself() {
		UUID adminId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		Chat chat = group(adminId, adminId, memberId);
		when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

		assertThatThrownBy(() -> chatService.inviteMembers(memberId, chatId, Set.of(UUID.randomUUID())))
				.isInstanceOf(ChatAccessDeniedException.class);
		assertThatThrownBy(() -> chatService.inviteMembers(adminId, chatId, Set.of(adminId)))
				.isInstanceOf(SelfInvitationNotAllowedException.class);
	}

	@Test
	void writesMessagesOnlyForMembersAndRejectsBlankContent() {
		UUID adminId = UUID.randomUUID();
		UUID outsiderId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		Chat chat = group(adminId, adminId);
		when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));
		when(messageRepository.save(any(Message.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Message message = chatService.writeMessage(adminId, chatId, "Hello");

		assertThat(message.getAuthorId()).isEqualTo(adminId);
		assertThat(message.getChat()).isSameAs(chat);
		assertThat(chat.getMessages()).containsExactly(message);
		assertThatThrownBy(() -> chatService.writeMessage(adminId, chatId, "  "))
				.isInstanceOf(InvalidMessageException.class);
		assertThatThrownBy(() -> chatService.writeMessage(outsiderId, chatId, "Hello"))
				.isInstanceOf(ChatAccessDeniedException.class);
	}

	@Test
	void getsMemberMessagesWithPageSizeLimitedToTwenty() {
		UUID memberId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		Chat chat = group(memberId, memberId);
		ReflectionTestUtils.setField(chat, "id", chatId);
		Pageable requestedPage = PageRequest.of(0, 50);
		when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));
		when(messageRepository.findByChatId(eq(chatId), any(Pageable.class)))
				.thenAnswer(invocation -> Page.empty(invocation.getArgument(1)));

		chatService.getMessages(memberId, chatId, requestedPage);

		ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
		verify(messageRepository).findByChatId(eq(chatId), pageableCaptor.capture());
		assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);
		assertThat(pageableCaptor.getValue().getSort().getOrderFor("date").isDescending()).isTrue();
		assertThat(pageableCaptor.getValue().getSort().getOrderFor("id")).isNotNull();
	}

	@Test
	void leavingGroupRemovesMemberAndPromotesDeterministicAdmin() {
		UUID oldAdminId = new UUID(1, 0);
		UUID remainingAdminId = new UUID(0, 1);
		UUID chatId = UUID.randomUUID();
		Chat chat = group(oldAdminId, oldAdminId, remainingAdminId);
		when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

		chatService.leaveChat(oldAdminId, chatId);

		assertThat(chat.getUsers()).extracting(ChatUser::getId)
				.containsExactly(remainingAdminId);
		assertThat(chat.getAdminId()).isEqualTo(remainingAdminId);
		verify(chatRepository).findById(chatId);
	}

	@Test
	void deletingLastGroupMemberDeletesTheChat() {
		UUID adminId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		Chat chat = group(adminId, adminId);
		when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

		chatService.leaveChat(adminId, chatId);

		assertThat(chat.getUsers()).isEmpty();
		verify(chatRepository).delete(chat);
	}

	@Test
	void groupAdminCanRemoveMembersButNonMembersCannotLeave() {
		UUID adminId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		UUID outsiderId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		Chat chat = group(adminId, adminId, memberId);
		when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

		chatService.removeMember(adminId, chatId, memberId);

		assertThat(chat.getUsers()).extracting(ChatUser::getId).containsExactly(adminId);
		assertThatThrownBy(() -> chatService.leaveChat(outsiderId, chatId))
				.isInstanceOf(ChatAccessDeniedException.class);
		assertThatThrownBy(() -> chatService.removeMember(adminId, chatId, memberId))
				.isInstanceOf(ChatMemberNotFoundException.class);
	}

	@Test
	void privateChatMembersCannotBeInvitedRemovedOrLeave() {
		UUID adminId = UUID.randomUUID();
		UUID targetId = UUID.randomUUID();
		UUID chatId = UUID.randomUUID();
		Chat chat = new Chat(Chat.Type.PRIVATE, adminId);
		chat.addUser(new ChatUser(adminId, "admin"));
		chat.addUser(new ChatUser(targetId, "target"));
		when(chatRepository.findById(chatId)).thenReturn(Optional.of(chat));

		assertThatThrownBy(() -> chatService.inviteMembers(adminId, chatId, Set.of(UUID.randomUUID())))
				.isInstanceOf(PrivateChatMembershipChangeNotAllowedException.class);
		assertThatThrownBy(() -> chatService.removeMember(adminId, chatId, targetId))
				.isInstanceOf(PrivateChatMembershipChangeNotAllowedException.class);
		assertThatThrownBy(() -> chatService.leaveChat(targetId, chatId))
				.isInstanceOf(PrivateChatMembershipChangeNotAllowedException.class);
		assertThat(chat.getUsers()).hasSize(2);
	}

	private Chat group(UUID adminId, UUID... memberIds) {
		Chat chat = new Chat(Chat.Type.GROUP, adminId);
		for (UUID memberId : memberIds) {
			chat.addUser(new ChatUser(memberId, memberId.toString()));
		}
		return chat;
	}

	private UserChat user(UUID id, String nickname) {
		return new UserChat(id, nickname);
	}
}
