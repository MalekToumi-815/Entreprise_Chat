package com.chat.auth_service.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import com.chat.auth_service.exception.InvalidRefreshTokenException;
import com.chat.auth_service.exception.TokenValidationException;

@Service
public class JwtTokenService {

	private static final String EMAIL_CLAIM = "email";
	private static final String TOKEN_TYPE_CLAIM = "token_type";
	private static final String ACCESS_TOKEN_TYPE = "access";
	private static final String REFRESH_TOKEN_TYPE = "refresh";

	private final JwtEncoder jwtEncoder;
	private final JwtDecoder jwtDecoder;
	private final Duration accessTokenTtl;
	private final Duration refreshTokenTtl;
	private final String issuer;

	public JwtTokenService(
			@Value("${jwt.secret}") String secret,
			@Value("${auth.jwt.access-token-ttl}") Duration accessTokenTtl,
			@Value("${auth.jwt.refresh-token-ttl}") Duration refreshTokenTtl,
			@Value("${auth.jwt.issuer}") String issuer) {
		byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
		if (secretBytes.length < 32) {
			throw new IllegalArgumentException("JWT_SECRET must contain at least 32 bytes for HS256.");
		}
		if (accessTokenTtl.isZero() || accessTokenTtl.isNegative()
				|| refreshTokenTtl.isZero() || refreshTokenTtl.isNegative()) {
			throw new IllegalArgumentException("JWT token lifetimes must be positive.");
		}
		if (issuer.isBlank()) {
			throw new IllegalArgumentException("JWT issuer must not be blank.");
		}

		SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");
		this.jwtEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey)
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
		this.jwtDecoder = decoder;
		this.accessTokenTtl = accessTokenTtl;
		this.refreshTokenTtl = refreshTokenTtl;
		this.issuer = issuer;
	}

	public IssuedTokenPair issueTokenPair(String email) {
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		return new IssuedTokenPair(
				issueToken(normalizedEmail, ACCESS_TOKEN_TYPE, accessTokenTtl),
				issueToken(normalizedEmail, REFRESH_TOKEN_TYPE, refreshTokenTtl));
	}

	public String validateAccessToken(String token) {
		return extractEmail(token, ACCESS_TOKEN_TYPE, TokenValidationException::new);
	}

	public String validateRefreshToken(String token) {
		return extractEmail(token, REFRESH_TOKEN_TYPE, InvalidRefreshTokenException::new);
	}

	public long accessTokenExpiresIn() {
		return accessTokenTtl.toSeconds();
	}

	public long refreshTokenExpiresIn() {
		return refreshTokenTtl.toSeconds();
	}

	private String issueToken(String email, String tokenType, Duration lifetime) {
		Instant issuedAt = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.subject(email)
				.issuedAt(issuedAt)
				.expiresAt(issuedAt.plus(lifetime))
				.id(UUID.randomUUID().toString())
				.claim(EMAIL_CLAIM, email)
				.claim(TOKEN_TYPE_CLAIM, tokenType)
				.build();

		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	private String extractEmail(
			String token,
			String expectedTokenType,
			Supplier<? extends RuntimeException> invalidTokenException) {
		try {
			Jwt jwt = jwtDecoder.decode(token);
			String email = jwt.getClaimAsString(EMAIL_CLAIM);
			String tokenType = jwt.getClaimAsString(TOKEN_TYPE_CLAIM);
			if (!expectedTokenType.equals(tokenType) || email == null || email.isBlank()) {
				throw invalidTokenException.get();
			}
			return email;
		} catch (JwtException | IllegalArgumentException exception) {
			throw invalidTokenException.get();
		}
	}

	public record IssuedTokenPair(String accessToken, String refreshToken) {
	}
}
