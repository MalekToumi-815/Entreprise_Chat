package com.chat.chat_service.filter;

import java.io.IOException;
import java.security.Principal;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class UserIdPrincipalFilter extends OncePerRequestFilter {

	private static final String USER_ID_HEADER = "X_USER_ID";

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String userIdHeader = request.getHeader(USER_ID_HEADER);
		if (userIdHeader == null || userIdHeader.isBlank()) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing X_USER_ID header.");
			return;
		}

		UUID userId;
		try {
			userId = UUID.fromString(userIdHeader);
		} catch (IllegalArgumentException exception) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid X_USER_ID header.");
			return;
		}

		Principal principal = () -> userId.toString();
		HttpServletRequest principalRequest = new HttpServletRequestWrapper(request) {
			@Override
			public Principal getUserPrincipal() {
				return principal;
			}

			@Override
			public String getRemoteUser() {
				return principal.getName();
			}
		};
		filterChain.doFilter(principalRequest, response);
	}
}
