package com.chat.auth_service.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.chat.auth_service.dto.CreateUserRequest;
import com.chat.auth_service.dto.LoginRequest;
import com.chat.auth_service.dto.LoginResponse;
import com.chat.auth_service.dto.RefreshTokenRequest;
import com.chat.auth_service.dto.RefreshTokenResponse;
import com.chat.auth_service.dto.ValidateTokenRequest;
import com.chat.auth_service.dto.ValidateTokenResponse;
import com.chat.auth_service.exception.AuthExceptionHandler;
import com.chat.auth_service.service.AuthService;

@WebMvcTest(AuthController.class)
@Import(AuthExceptionHandler.class)
class AuthControllerTest {

	private static final UUID USER_ID = UUID.fromString("6b92422e-5ceb-4e98-8e74-a4d25ab4beba");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthService authService;

	@Test
	void signsUpAndReturnsCreatedStatus() throws Exception {
		CreateUserRequest request = new CreateUserRequest("alice", "alice@example.com", "password123");

		mockMvc.perform(post("/api/auth/signup")
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"nickname":"alice","mail":"alice@example.com","password":"password123"}
						"""))
				.andExpect(status().isCreated());

		verify(authService).signUp(request);
	}

	@Test
	void rejectsInvalidSignupRequestBeforeCallingService() throws Exception {
		mockMvc.perform(post("/api/auth/signup")
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"nickname":"a","mail":"invalid","password":"short"}
						"""))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(authService);
	}

	@Test
	void logsInAndReturnsBothTokensAndUserId() throws Exception {
		LoginRequest request = new LoginRequest("alice@example.com", "password123");
		when(authService.login(request)).thenReturn(new LoginResponse(
				"access-token", "refresh-token", "Bearer", 900, 86_400, USER_ID));

		mockMvc.perform(post("/api/auth/login")
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"alice@example.com","password":"password123"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.access_token").value("access-token"))
				.andExpect(jsonPath("$.refresh_token").value("refresh-token"))
				.andExpect(jsonPath("$.access_token_expires_in").value(900))
				.andExpect(jsonPath("$.refresh_token_expires_in").value(86_400))
				.andExpect(jsonPath("$.user_id").value(USER_ID.toString()))
				.andExpect(jsonPath("$.email").doesNotExist());

		verify(authService).login(eq(request));
	}

	@Test
	void refreshesTokens() throws Exception {
		RefreshTokenRequest request = new RefreshTokenRequest("old-refresh-token");
		when(authService.refresh(request)).thenReturn(new RefreshTokenResponse(
				"new-access-token", "new-refresh-token", "Bearer", 900, 86_400));

		mockMvc.perform(post("/api/auth/refresh")
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"refresh_token":"old-refresh-token"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.access_token").value("new-access-token"))
				.andExpect(jsonPath("$.refresh_token").value("new-refresh-token"))
				.andExpect(jsonPath("$.access_token_expires_in").value(900))
				.andExpect(jsonPath("$.refresh_token_expires_in").value(86_400));

		verify(authService).refresh(request);
	}

	@Test
	void validatesAccessTokenAndReturnsUserId() throws Exception {
		ValidateTokenRequest request = new ValidateTokenRequest("access-token");
		when(authService.validateAccessToken(request))
				.thenReturn(new ValidateTokenResponse(USER_ID));

		mockMvc.perform(post("/api/auth/validate")
				.header("X-Internal-Secret", "b656adf412a34c2dfbf5d6e25ae67bf3ceea05d15b2c0b46ac94bf88fc7c555b")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"access_token":"access-token"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user_id").value(USER_ID.toString()));

		verify(authService).validateAccessToken(request);
	}
}
