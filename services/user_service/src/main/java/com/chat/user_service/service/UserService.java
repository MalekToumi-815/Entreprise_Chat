package com.chat.user_service.service;

import java.util.Locale;
import java.util.UUID;

import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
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

@Service
@Validated
@Transactional
public class UserService {

	private static final Logger log = LoggerFactory.getLogger(UserService.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final UserEventPublisher userEventPublisher;

	public UserService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			UserEventPublisher userEventPublisher) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.userEventPublisher = userEventPublisher;
	}

	public UserResponse createUser(@Valid CreateUserRequest request) {
		String nickname = request.nickname().trim();
		String mail = normalizeMail(request.mail());

		if (userRepository.existsByNickname(nickname)) {
			log.warn("User creation rejected: duplicate nickname");
			throw new DuplicateNicknameException();
		}
		if (userRepository.existsByMailIgnoreCase(mail)) {
			log.warn("User creation rejected: duplicate email");
			throw new DuplicateEmailException();
		}

		User user = new User(nickname, mail, passwordEncoder.encode(request.password()));
		User savedUser = userRepository.save(user);
		userEventPublisher.publish(UserEvent.from(savedUser), UserEventPublisher.ADD_EVENT_TYPE);
		log.info("User created userId={}", savedUser.getId());
		return UserResponse.from(savedUser);
	}

	@Transactional(readOnly = true)
	public UserResponse getUser(UUID id) {
		User user = findUser(id);
		log.debug("User retrieved userId={}", id);
		return UserResponse.from(user);
	}

	@Transactional(readOnly = true)
	public UserResponse getUserByNickname(String nickname) {
		UserResponse user = userRepository.findByNickname(nickname.trim())
				.map(UserResponse::from)
				.orElseThrow(UserNotFoundException::new);
		log.debug("User retrieved by nickname");
		return user;
	}

	@Transactional(readOnly = true)
	public Page<UserResponse> searchUsers(String nickname, String mail, Pageable pageable) {
		Page<UserResponse> users = userRepository.searchByFilters(
				normalizeFilter(nickname), normalizeFilter(mail), pageable)
				.map(UserResponse::from);
		log.debug("User search completed resultCount={} page={}", users.getNumberOfElements(), users.getNumber());
		return users;
	}

	public UserResponse updateUser(UUID id, @Valid UpdateUserRequest request) {
		User user = findUser(id);
		String nickname = request.nickname().trim();
		String mail = normalizeMail(request.mail());

		if (userRepository.existsByNicknameAndIdNot(nickname, id)) {
			log.warn("User update rejected: duplicate nickname userId={}", id);
			throw new DuplicateNicknameException();
		}
		if (userRepository.existsByMailIgnoreCaseAndIdNot(mail, id)) {
			log.warn("User update rejected: duplicate email userId={}", id);
			throw new DuplicateEmailException();
		}

		if (request.oldPassword() != null && !request.oldPassword().isBlank()) {
			if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
				log.warn("User password update rejected: current password did not match userId={}", id);
				throw new InvalidUserDataException("The current password is incorrect.");
			}
			user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
		}

		user.setNickname(nickname);
		user.setMail(mail);
		User savedUser = userRepository.save(user);
		userEventPublisher.publish(UserEvent.from(savedUser), UserEventPublisher.UPDATE_EVENT_TYPE);
		log.info("User updated userId={}", savedUser.getId());
		return UserResponse.from(savedUser);
	}

	private User findUser(UUID id) {
		return userRepository.findById(id).orElseThrow(() -> {
			log.warn("User lookup failed: user not found userId={}", id);
			return new UserNotFoundException();
		});
	}

	private String normalizeMail(String mail) {
		return mail.trim().toLowerCase(Locale.ROOT);
	}

	private String normalizeFilter(String filter) {
		return filter == null || filter.isBlank() ? null : filter.trim().toLowerCase(Locale.ROOT);
	}
}
