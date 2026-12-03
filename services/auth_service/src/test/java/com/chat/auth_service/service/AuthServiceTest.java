package com.chat.auth_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;

import com.chat.auth_service.dto.LoginRequest;
import com.chat.auth_service.dto.LoginResponse;
import com.chat.auth_service.dto.RefreshTokenRequest;
import com.chat.auth_service.dto.RefreshTokenResponse;
import com.chat.auth_service.dto.ValidateTokenRequest;
import com.chat.auth_service.dto.ValidateTokenResponse;
import com.chat.auth_service.entity.Auth;
import com.chat.auth_service.exception.DuplicateEmailException;
import com.chat.auth_service.exception.InvalidCredentialsException;
import com.chat.auth_service.repository.AuthRepository;
import com.chat.auth_service.service.JwtTokenService.IssuedTokenPair;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	private static final UUID USER_ID = UUID.fromString("6b92422e-5ceb-4e98-8e74-a4d25ab4beba");

	@Mock
	private AuthRepository authRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtTokenService jwtTokenService;

	@Mock
	private RestClient userServiceRestClient;

	@InjectMocks
	private AuthService authService;

	@Test
	void savesCredentialsWithEncodedPassword() {
		when(authRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("encoded-password");

		authService.saveCredentials(USER_ID, " User@Example.com ", "password123");

		ArgumentCaptor<Auth> authCaptor = ArgumentCaptor.forClass(Auth.class);
		verify(authRepository).saveAndFlush(authCaptor.capture());
		assertThat(authCaptor.getValue().getId()).isEqualTo(USER_ID);
		assertThat(authCaptor.getValue().getEmail()).isEqualTo("user@example.com");
		assertThat(authCaptor.getValue().getPasswordHash()).isEqualTo("encoded-password");
	}

	@Test
	void rejectsDuplicateCredentialsWithoutEncodingPassword() {
		when(authRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(true);

		assertThatThrownBy(() -> authService.saveCredentials(USER_ID, "user@example.com", "password123"))
				.isInstanceOf(DuplicateEmailException.class);

		verify(passwordEncoder, never()).encode(any());
		verify(authRepository, never()).saveAndFlush(any(Auth.class));
	}

	@Test
	void logsInWithValidCredentialsAndReturnsTokenLifetimes() {
		Auth auth = new Auth(USER_ID, "user@example.com", "encoded-password");
		IssuedTokenPair tokens = new IssuedTokenPair("access-token", "refresh-token");
		when(authRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(auth));
		when(passwordEncoder.matches("password123", "encoded-password")).thenReturn(true);
		when(jwtTokenService.issueTokenPair(USER_ID)).thenReturn(tokens);
		when(jwtTokenService.accessTokenExpiresIn()).thenReturn(900L);
		when(jwtTokenService.refreshTokenExpiresIn()).thenReturn(86_400L);

		LoginResponse response = authService.login(new LoginRequest("user@example.com", "password123"));

		assertThat(response).isEqualTo(new LoginResponse(
				"access-token", "refresh-token", "Bearer", 900, 86_400, USER_ID));
	}

	@Test
	void rejectsInvalidLoginCredentials() {
		Auth auth = new Auth(USER_ID, "user@example.com", "encoded-password");
		when(authRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(auth));
		when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);

		assertThatThrownBy(() -> authService.login(new LoginRequest("user@example.com", "wrong-password")))
				.isInstanceOf(InvalidCredentialsException.class);

		verify(jwtTokenService, never()).issueTokenPair(any());
	}

	@Test
	void refreshesBothTokensFromAValidRefreshToken() {
		IssuedTokenPair tokens = new IssuedTokenPair("new-access-token", "new-refresh-token");
		when(jwtTokenService.validateRefreshToken("refresh-token")).thenReturn(USER_ID);
		when(jwtTokenService.issueTokenPair(USER_ID)).thenReturn(tokens);
		when(jwtTokenService.accessTokenExpiresIn()).thenReturn(900L);
		when(jwtTokenService.refreshTokenExpiresIn()).thenReturn(86_400L);

		RefreshTokenResponse response = authService.refresh(new RefreshTokenRequest("refresh-token"));

		assertThat(response).isEqualTo(new RefreshTokenResponse(
				"new-access-token", "new-refresh-token", "Bearer", 900, 86_400));
	}

	@Test
	void validatesAccessTokenAndReturnsEmail() {
		Auth auth = new Auth(USER_ID, "user@example.com", "encoded-password");
		when(jwtTokenService.validateAccessToken("access-token")).thenReturn(USER_ID);
		when(authRepository.findById(USER_ID)).thenReturn(Optional.of(auth));

		ValidateTokenResponse response = authService.validateAccessToken(
				new ValidateTokenRequest("access-token"));

		assertThat(response).isEqualTo(new ValidateTokenResponse("user@example.com"));
	}
}
