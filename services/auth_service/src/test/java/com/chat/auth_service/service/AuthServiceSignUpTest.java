package com.chat.auth_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.chat.auth_service.dto.CreateUserRequest;
import com.chat.auth_service.entity.Auth;
import com.chat.auth_service.exception.UserServiceException;
import com.chat.auth_service.repository.AuthRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceSignUpTest {

	private static final UUID USER_ID = UUID.fromString("6b92422e-5ceb-4e98-8e74-a4d25ab4beba");

	@Mock
	private AuthRepository authRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtTokenService jwtTokenService;

	private MockRestServiceServer mockRestServiceServer;

	private AuthService authService;

	@BeforeEach
	void setUpRestClient() {
		RestClient.Builder builder = RestClient.builder().baseUrl("http://user-service");
		mockRestServiceServer = MockRestServiceServer.bindTo(builder).build();
		authService = new AuthService(authRepository, passwordEncoder, jwtTokenService, builder.build());
	}

	@Test
	void createsUserRemotelyBeforeSavingCredentials() {
		CreateUserRequest request = new CreateUserRequest("alice", "alice@example.com", "password123");
		mockRestServiceServer.expect(requestTo("http://user-service/api/users"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().json(
						"{\"nickname\":\"alice\",\"mail\":\"alice@example.com\",\"password\":\"password123\"}"))
				.andRespond(withStatus(HttpStatus.CREATED)
						.contentType(MediaType.APPLICATION_JSON)
						.body("{\"id\":\"" + USER_ID + "\",\"nickname\":\"alice\",\"mail\":\"alice@example.com\"}"));
		when(authRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("encoded-password");

		authService.signUp(request);
		mockRestServiceServer.verify();

		ArgumentCaptor<Auth> authCaptor = ArgumentCaptor.forClass(Auth.class);
		verify(authRepository).saveAndFlush(authCaptor.capture());
		assertThat(authCaptor.getValue().getId()).isEqualTo(USER_ID);
		assertThat(authCaptor.getValue().getEmail()).isEqualTo("alice@example.com");
		assertThat(authCaptor.getValue().getPasswordHash()).isEqualTo("encoded-password");
	}

	@Test
	void doesNotSaveCredentialsWhenUserServiceRejectsDuplicateEmail() {
		CreateUserRequest request = new CreateUserRequest("alice", "alice@example.com", "password123");
		mockRestServiceServer.expect(requestTo("http://user-service/api/users"))
				.andRespond(withStatus(HttpStatus.CONFLICT)
						.contentType(MediaType.APPLICATION_PROBLEM_JSON)
						.body("""
								{"title":"Duplicate user data","status":409,"detail":"Email already exists.",
								"code":"DUPLICATE_EMAIL"}
								"""));

		assertThatThrownBy(() -> authService.signUp(request))
				.isInstanceOf(UserServiceException.class)
				.satisfies(exception -> {
					UserServiceException userServiceException = (UserServiceException) exception;
					assertThat(userServiceException.getStatus()).isEqualTo(HttpStatus.CONFLICT);
					assertThat(new String(userServiceException.getResponseBody(), StandardCharsets.UTF_8))
							.contains("DUPLICATE_EMAIL");
				});
		mockRestServiceServer.verify();
		verify(authRepository, never()).saveAndFlush(any(Auth.class));
	}
}
