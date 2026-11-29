package com.chat.user_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.chat.user_service.dto.CreateUserRequest;
import com.chat.user_service.dto.UpdateUserRequest;
import com.chat.user_service.dto.UserResponse;
import com.chat.user_service.entity.User;
import com.chat.user_service.event.UserEvent;
import com.chat.user_service.event.UserEventPublisher;
import com.chat.user_service.exception.DuplicateEmailException;
import com.chat.user_service.exception.DuplicateNicknameException;
import com.chat.user_service.exception.InvalidUserDataException;
import com.chat.user_service.exception.UserNotFoundException;
import com.chat.user_service.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private UserEventPublisher userEventPublisher;

	@InjectMocks
	private UserService userService;

	@Test
	void createsUserWithNormalizedMailAndEncodedPassword() {
		UUID id = UUID.randomUUID();
		User savedUser = user(id, "new-user", "new.user@example.com", "encoded-password");
		when(userRepository.existsByNickname("new-user")).thenReturn(false);
		when(userRepository.existsByMailIgnoreCase("new.user@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
		when(userRepository.save(any(User.class))).thenReturn(savedUser);

		UserResponse response = userService.createUser(
				new CreateUserRequest("new-user", " New.User@Example.com ", "password123"));

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		assertThat(userCaptor.getValue().getNickname()).isEqualTo("new-user");
		assertThat(userCaptor.getValue().getMail()).isEqualTo("new.user@example.com");
		assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("encoded-password");
		assertThat(response).isEqualTo(new UserResponse(id, "new-user", "new.user@example.com"));

		ArgumentCaptor<UserEvent> eventCaptor = ArgumentCaptor.forClass(UserEvent.class);
		InOrder inOrder = org.mockito.Mockito.inOrder(userRepository, userEventPublisher);
		inOrder.verify(userRepository).save(userCaptor.getValue());
		inOrder.verify(userEventPublisher).publish(eventCaptor.capture(), eq(UserEventPublisher.ADD_EVENT_TYPE));
		assertThat(eventCaptor.getValue().eventId()).isNotNull();
		assertThat(eventCaptor.getValue().occurredAt()).isNotNull();
		assertThat(eventCaptor.getValue().userId()).isEqualTo(id);
		assertThat(eventCaptor.getValue().nickname()).isEqualTo("new-user");
		assertThat(eventCaptor.getValue().mail()).isEqualTo("new.user@example.com");
	}

	@Test
	void rejectsDuplicateNicknameOnCreate() {
		when(userRepository.existsByNickname("existing-user")).thenReturn(true);

		assertThatThrownBy(() -> userService.createUser(
				new CreateUserRequest("existing-user", "new@example.com", "password123")))
				.isInstanceOf(DuplicateNicknameException.class);

		verify(userRepository, never()).save(any(User.class));
		verify(userEventPublisher, never()).publish(any(), any());
	}

	@Test
	void rejectsDuplicateMailOnCreate() {
		when(userRepository.existsByNickname("new-user")).thenReturn(false);
		when(userRepository.existsByMailIgnoreCase("existing@example.com")).thenReturn(true);

		assertThatThrownBy(() -> userService.createUser(
				new CreateUserRequest("new-user", "Existing@Example.com", "password123")))
				.isInstanceOf(DuplicateEmailException.class);

		verify(userRepository, never()).save(any(User.class));
		verify(userEventPublisher, never()).publish(any(), any());
	}

	@Test
	void fetchesUsersByIdAndNickname() {
		UUID id = UUID.randomUUID();
		User foundUser = user(id, "found-user", "found@example.com", "encoded-password");
		when(userRepository.findById(id)).thenReturn(Optional.of(foundUser));
		when(userRepository.findByNickname("found-user")).thenReturn(Optional.of(foundUser));

		assertThat(userService.getUser(id))
				.isEqualTo(new UserResponse(id, "found-user", "found@example.com"));
		assertThat(userService.getUserByNickname(" found-user "))
				.isEqualTo(new UserResponse(id, "found-user", "found@example.com"));
	}

	@Test
	void throwsNotFoundWhenFetchingMissingUser() {
		UUID id = UUID.randomUUID();
		when(userRepository.findById(id)).thenReturn(Optional.empty());
		when(userRepository.findByNickname("missing-user")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> userService.getUser(id)).isInstanceOf(UserNotFoundException.class);
		assertThatThrownBy(() -> userService.getUserByNickname("missing-user"))
				.isInstanceOf(UserNotFoundException.class);
	}

	@Test
	void updatesProfileWithoutChangingPasswordWhenPasswordFieldsAreAbsent() {
		UUID id = UUID.randomUUID();
		User existingUser = user(id, "old-name", "old@example.com", "encoded-password");
		User updatedUser = user(id, "new-name", "new@example.com", "encoded-password");
		when(userRepository.findById(id)).thenReturn(Optional.of(existingUser));
		when(userRepository.existsByNicknameAndIdNot("new-name", id)).thenReturn(false);
		when(userRepository.existsByMailIgnoreCaseAndIdNot("new@example.com", id)).thenReturn(false);
		when(userRepository.save(existingUser)).thenReturn(updatedUser);

		UserResponse response = userService.updateUser(id,
				new UpdateUserRequest("new-name", "new@example.com", null, null));

		verify(existingUser).setNickname("new-name");
		verify(existingUser).setMail("new@example.com");
		verify(existingUser, never()).setPasswordHash(any());
		assertThat(response).isEqualTo(new UserResponse(id, "new-name", "new@example.com"));
		ArgumentCaptor<UserEvent> eventCaptor = ArgumentCaptor.forClass(UserEvent.class);
		verify(userEventPublisher).publish(eventCaptor.capture(), eq(UserEventPublisher.UPDATE_EVENT_TYPE));
		assertThat(eventCaptor.getValue().userId()).isEqualTo(id);
		assertThat(eventCaptor.getValue().nickname()).isEqualTo("new-name");
		assertThat(eventCaptor.getValue().mail()).isEqualTo("new@example.com");
	}

	@Test
	void rejectsDuplicateNicknameAndMailOnUpdate() {
		UUID id = UUID.randomUUID();
		User existingUser = user(id, "current-name", "current@example.com", "encoded-password");
		when(userRepository.findById(id)).thenReturn(Optional.of(existingUser));
		when(userRepository.existsByNicknameAndIdNot("taken-name", id)).thenReturn(true);

		assertThatThrownBy(() -> userService.updateUser(id,
				new UpdateUserRequest("taken-name", "new@example.com", null, null)))
				.isInstanceOf(DuplicateNicknameException.class);

		when(userRepository.existsByNicknameAndIdNot("current-name", id)).thenReturn(false);
		when(userRepository.existsByMailIgnoreCaseAndIdNot("taken@example.com", id)).thenReturn(true);
		assertThatThrownBy(() -> userService.updateUser(id,
				new UpdateUserRequest("current-name", "taken@example.com", null, null)))
				.isInstanceOf(DuplicateEmailException.class);

		verify(userRepository, never()).save(any(User.class));
		verify(userEventPublisher, never()).publish(any(), any());
	}

	@Test
	void rejectsPasswordChangeWhenCurrentPasswordDoesNotMatch() {
		UUID id = UUID.randomUUID();
		User existingUser = user(id, "current-name", "current@example.com", "encoded-old-password");
		when(userRepository.findById(id)).thenReturn(Optional.of(existingUser));
		when(userRepository.existsByNicknameAndIdNot("current-name", id)).thenReturn(false);
		when(userRepository.existsByMailIgnoreCaseAndIdNot("current@example.com", id)).thenReturn(false);
		when(passwordEncoder.matches("wrong-password", "encoded-old-password")).thenReturn(false);

		assertThatThrownBy(() -> userService.updateUser(id,
				new UpdateUserRequest("current-name", "current@example.com", "wrong-password", "newPassword123")))
				.isInstanceOf(InvalidUserDataException.class)
				.hasMessage("The current password is incorrect.");

		verify(userRepository, never()).save(any(User.class));
		verify(userEventPublisher, never()).publish(any(), any());
		verify(passwordEncoder, never()).encode("newPassword123");
	}

	@Test
	void changesPasswordWhenCurrentPasswordMatches() {
		UUID id = UUID.randomUUID();
		User existingUser = user(id, "current-name", "current@example.com", "encoded-old-password");
		User updatedUser = user(id, "current-name", "current@example.com", "encoded-new-password");
		when(userRepository.findById(id)).thenReturn(Optional.of(existingUser));
		when(userRepository.existsByNicknameAndIdNot("current-name", id)).thenReturn(false);
		when(userRepository.existsByMailIgnoreCaseAndIdNot("current@example.com", id)).thenReturn(false);
		when(passwordEncoder.matches("oldPassword123", "encoded-old-password")).thenReturn(true);
		when(passwordEncoder.encode("newPassword123")).thenReturn("encoded-new-password");
		when(userRepository.save(existingUser)).thenReturn(updatedUser);

		userService.updateUser(id,
				new UpdateUserRequest("current-name", "current@example.com", "oldPassword123", "newPassword123"));

		verify(existingUser).setPasswordHash("encoded-new-password");
		verify(userRepository).save(existingUser);
	}

	@Test
	void searchesByNormalizedFiltersAndForwardsPagination() {
		UUID id = UUID.randomUUID();
		User foundUser = user(id, "alice", "alice@example.com", "encoded-password");
		Pageable pageable = PageRequest.of(1, 5, Sort.by("nickname"));
		Page<User> users = new PageImpl<>(List.of(foundUser), pageable, 10);
		when(userRepository.searchByFilters("alice", "example.com", pageable)).thenReturn(users);

		Page<UserResponse> results = userService.searchUsers(" Alice ", " Example.com ", pageable);

		assertThat(results.getTotalElements()).isEqualTo(10);
		assertThat(results.getNumber()).isEqualTo(1);
		assertThat(results.getSize()).isEqualTo(5);
		assertThat(results.getContent())
				.containsExactly(new UserResponse(id, "alice", "alice@example.com"));
		verify(userRepository).searchByFilters("alice", "example.com", pageable);
	}

	@Test
	void convertsBlankSearchFiltersToNull() {
		Pageable pageable = PageRequest.of(0, 10);
		when(userRepository.searchByFilters(null, null, pageable)).thenReturn(Page.empty(pageable));

		assertThat(userService.searchUsers("  ", null, pageable)).isEmpty();

		verify(userRepository).searchByFilters(null, null, pageable);
	}

	private User user(UUID id, String nickname, String mail, String passwordHash) {
		User user = org.mockito.Mockito.mock(User.class);
		lenient().when(user.getId()).thenReturn(id);
		lenient().when(user.getNickname()).thenReturn(nickname);
		lenient().when(user.getMail()).thenReturn(mail);
		lenient().when(user.getPasswordHash()).thenReturn(passwordHash);
		return user;
	}
}
