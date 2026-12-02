package com.chat.auth_service.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.chat.auth_service.dto.LoginRequest;
import com.chat.auth_service.dto.LoginResponse;
import com.chat.auth_service.dto.RefreshTokenRequest;
import com.chat.auth_service.dto.RefreshTokenResponse;
import com.chat.auth_service.dto.ValidateTokenRequest;
import com.chat.auth_service.dto.ValidateTokenResponse;
import com.chat.auth_service.service.AuthService;
import com.chat.user_service.dto.CreateUserRequest;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	public void signUp(@Valid @RequestBody CreateUserRequest request) {
		authService.signUp(request);
	}

	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@PostMapping("/refresh")
	public RefreshTokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
		return authService.refresh(request);
	}

	@PostMapping("/validate")
	public ValidateTokenResponse validateAccessToken(@Valid @RequestBody ValidateTokenRequest request) {
		return authService.validateAccessToken(request);
	}
}
