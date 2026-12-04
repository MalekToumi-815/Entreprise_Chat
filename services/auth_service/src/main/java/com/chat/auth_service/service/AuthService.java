package com.chat.auth_service.service;

import java.util.Locale;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.chat.auth_service.dto.CreateUserRequest;
import com.chat.auth_service.dto.LoginRequest;
import com.chat.auth_service.dto.LoginResponse;
import com.chat.auth_service.dto.RefreshTokenRequest;
import com.chat.auth_service.dto.RefreshTokenResponse;
import com.chat.auth_service.dto.UserResponse;
import com.chat.auth_service.dto.ValidateTokenRequest;
import com.chat.auth_service.dto.ValidateTokenResponse;
import com.chat.auth_service.entity.Auth;
import com.chat.auth_service.exception.AuthCredentialsSaveException;
import com.chat.auth_service.exception.DuplicateEmailException;
import com.chat.auth_service.exception.InvalidCredentialsException;
import com.chat.auth_service.exception.TokenValidationException;
import com.chat.auth_service.exception.UserServiceException;
import com.chat.auth_service.exception.UserServiceUnavailableException;
import com.chat.auth_service.repository.AuthRepository;

@Service
@Validated
public class AuthService {

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);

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
			UUID userId,
			@NotBlank @Email @Size(max = 254) String email,
			@NotBlank @Size(min = 8, max = 100) String password) {
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		if (authRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			log.warn("Signup rejected: duplicate account");
			throw new DuplicateEmailException();
		}

		Auth auth = new Auth(userId, normalizedEmail, passwordEncoder.encode(password));
		try {
			authRepository.saveAndFlush(auth);
		} catch (DataIntegrityViolationException exception) {
			log.warn("Signup rejected: duplicate account");
			throw new DuplicateEmailException();
		} catch (DataAccessException exception) {
			throw new AuthCredentialsSaveException(exception);
		}
	}

	public void signUp(@Valid CreateUserRequest request) {
		UserResponse user;
		try {
			user = userServiceRestClient.post()
					.uri("/api/users")
					.body(request)
					.retrieve()
					.body(UserResponse.class);
		} catch (RestClientResponseException exception) {
			throw new UserServiceException(exception);
		} catch (RestClientException exception) {
			throw new UserServiceUnavailableException(exception);
		}

		if (user == null || user.id() == null) {
			throw new IllegalStateException("The user service response did not contain a user ID.");
		}
		saveCredentials(user.id(), request.mail(), request.password());
		log.info("Signup succeeded for userId {}", user.id());
	}

	@Transactional(readOnly = true)
	public LoginResponse login(@Valid LoginRequest request) {
		Auth auth;
		try {
			auth = authRepository.findByEmailIgnoreCase(request.email().trim())
					.filter(credentials -> passwordEncoder.matches(request.password(), credentials.getPasswordHash()))
					.orElseThrow(InvalidCredentialsException::new);
		} catch (InvalidCredentialsException exception) {
			log.warn("Login failed for credentials for email {}", request.email());
			throw exception;
		}

		JwtTokenService.IssuedTokenPair tokens = jwtTokenService.issueTokenPair(auth.getId());
		log.info("Login succeeded for userId {}", auth.getId());
		return new LoginResponse(
				tokens.accessToken(),
				tokens.refreshToken(),
				"Bearer",
				jwtTokenService.accessTokenExpiresIn(),
				jwtTokenService.refreshTokenExpiresIn(),
				auth.getId());
	}

	@Transactional(readOnly = true)
	public RefreshTokenResponse refresh(@Valid RefreshTokenRequest request) {
		UUID userId = jwtTokenService.validateRefreshToken(request.refreshToken());
		JwtTokenService.IssuedTokenPair tokens = jwtTokenService.issueTokenPair(userId);
		return new RefreshTokenResponse(
				tokens.accessToken(),
				tokens.refreshToken(),
				"Bearer",
				jwtTokenService.accessTokenExpiresIn(),
				jwtTokenService.refreshTokenExpiresIn());
	}

	@Transactional(readOnly = true)
	public ValidateTokenResponse validateAccessToken(@Valid ValidateTokenRequest request) {
		UUID userId;
		try {
			userId = jwtTokenService.validateAccessToken(request.accessToken());
		} catch (TokenValidationException exception) {
			log.warn("Access-token validation failed: token is invalid, expired, malformed, or has invalid claims");
			throw exception;
		}
		if (!authRepository.existsById(userId)) {
			log.warn("Access-token validation failed: no account is associated with the token");
			throw new TokenValidationException();
		}
		log.debug("Access-token validation succeeded for userId {}", userId);
		return new ValidateTokenResponse(userId);
	}

}
