package com.chat.auth_service.service;

import java.util.Locale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.chat.auth_service.dto.LoginRequest;
import com.chat.auth_service.dto.LoginResponse;
import com.chat.auth_service.dto.RefreshTokenRequest;
import com.chat.auth_service.dto.RefreshTokenResponse;
import com.chat.auth_service.dto.ValidateTokenRequest;
import com.chat.auth_service.dto.ValidateTokenResponse;
import com.chat.auth_service.entity.Auth;
import com.chat.auth_service.exception.AuthCredentialsSaveException;
import com.chat.auth_service.exception.DuplicateEmailException;
import com.chat.auth_service.exception.InvalidCredentialsException;
import com.chat.auth_service.exception.UserServiceException;
import com.chat.auth_service.exception.UserServiceUnavailableException;
import com.chat.auth_service.repository.AuthRepository;
import com.chat.user_service.dto.CreateUserRequest;

@Service
@Validated
public class AuthService {

	private final AuthRepository authRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenService jwtTokenService;
	private final RestClient userServiceRestClient;

	public AuthService(
			AuthRepository authRepository,
			PasswordEncoder passwordEncoder,
			JwtTokenService jwtTokenService,
			RestClient userServiceRestClient) {
		this.authRepository = authRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtTokenService = jwtTokenService;
		this.userServiceRestClient = userServiceRestClient;
	}

	@Transactional
	public void saveCredentials(
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 8, max = 100) String password) {
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		if (authRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new DuplicateEmailException();
		}

		Auth auth = new Auth(normalizedEmail, passwordEncoder.encode(password));
		try {
			authRepository.saveAndFlush(auth);
		} catch (DataIntegrityViolationException exception) {
			throw new DuplicateEmailException();
		} catch (DataAccessException exception) {
			throw new AuthCredentialsSaveException(exception);
		}
	}

	public void signUp(@Valid CreateUserRequest request) {
		try {
			userServiceRestClient.post()
					.uri("/api/users")
					.body(request)
					.retrieve()
					.toBodilessEntity();
		} catch (RestClientResponseException exception) {
			throw new UserServiceException(exception);
		} catch (RestClientException exception) {
			throw new UserServiceUnavailableException(exception);
		}

		saveCredentials(request.mail(), request.password());
	}

	@Transactional(readOnly = true)
	public LoginResponse login(@Valid LoginRequest request) {
		Auth auth = authRepository.findByEmailIgnoreCase(request.email().trim())
				.filter(credentials -> passwordEncoder.matches(request.password(), credentials.getPasswordHash()))
				.orElseThrow(InvalidCredentialsException::new);

		JwtTokenService.IssuedTokenPair tokens = jwtTokenService.issueTokenPair(auth.getEmail());
		return new LoginResponse(
				tokens.accessToken(),
				tokens.refreshToken(),
				"Bearer",
				jwtTokenService.accessTokenExpiresIn(),
				jwtTokenService.refreshTokenExpiresIn(),
				auth.getEmail());
	}

	@Transactional(readOnly = true)
	public RefreshTokenResponse refresh(@Valid RefreshTokenRequest request) {
		String email = jwtTokenService.validateRefreshToken(request.refreshToken());
		JwtTokenService.IssuedTokenPair tokens = jwtTokenService.issueTokenPair(email);
		return new RefreshTokenResponse(
				tokens.accessToken(),
				tokens.refreshToken(),
				"Bearer",
				jwtTokenService.accessTokenExpiresIn(),
				jwtTokenService.refreshTokenExpiresIn());
	}

	@Transactional(readOnly = true)
	public ValidateTokenResponse validateAccessToken(@Valid ValidateTokenRequest request) {
		String email = jwtTokenService.validateAccessToken(request.accessToken());
		return new ValidateTokenResponse(true, email);
	}

}
