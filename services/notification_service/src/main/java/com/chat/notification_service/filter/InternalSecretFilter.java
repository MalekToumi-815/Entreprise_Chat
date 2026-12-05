package com.chat.notification_service.filter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class InternalSecretFilter extends OncePerRequestFilter {
	public static final String INTERNAL_SECRET_HEADER = "X-Internal-Secret";
	private final String internalSecret;

	public InternalSecretFilter(@Value("${internal.shared-secret}") String internalSecret) {
		if (internalSecret.isBlank()) {
			throw new IllegalArgumentException("The internal shared secret must not be blank.");
		}
		this.internalSecret = internalSecret;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String suppliedSecret = request.getHeader(INTERNAL_SECRET_HEADER);
		boolean valid = suppliedSecret != null
				&& MessageDigest.isEqual(
						suppliedSecret.getBytes(StandardCharsets.UTF_8),
						internalSecret.getBytes(StandardCharsets.UTF_8));
		if (!valid) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing or invalid internal secret.");
			return;
		}
		filterChain.doFilter(request, response);
	}
}
