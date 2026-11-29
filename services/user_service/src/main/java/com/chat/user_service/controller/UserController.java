package com.chat.user_service.controller;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.chat.user_service.dto.CreateUserRequest;
import com.chat.user_service.dto.UpdateUserRequest;
import com.chat.user_service.dto.UserResponse;
import com.chat.user_service.service.UserService;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
		return userService.createUser(request);
	}

	@GetMapping("/{id}")
	public UserResponse getUser(@PathVariable UUID id) {
		return userService.getUser(id);
	}

	@GetMapping("/by-nickname/{nickname}")
	public UserResponse getUserByNickname(@PathVariable String nickname) {
		return userService.getUserByNickname(nickname);
	}

	@GetMapping
	public Page<UserResponse> searchUsers(
			@RequestParam(required = false) String nickname,
			@RequestParam(required = false) String mail,
			Pageable pageable) {
		return userService.searchUsers(nickname, mail, pageable);
	}

	@PutMapping("/{id}")
	public UserResponse updateUser(
			@PathVariable UUID id,
			@Valid @RequestBody UpdateUserRequest request) {
		return userService.updateUser(id, request);
	}
}
