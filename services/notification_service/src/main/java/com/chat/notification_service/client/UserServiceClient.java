package com.chat.notification_service.client;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.chat.notification_service.dto.UserServiceUserResponse;
import com.chat.notification_service.exception.RecipientUserLookupException;

@Component
public class UserServiceClient {

	private final RestClient restClient;

	public UserServiceClient(
			RestClient.Builder restClientBuilder,
			@Value("${user-service.base-url}") String baseUrl) {
		this.restClient = restClientBuilder.baseUrl(baseUrl).build();
	}

	public String getMail(UUID userId) {
		if (userId == null) {
			throw new RecipientUserLookupException(null, new IllegalArgumentException("User ID must not be null"));
		}

		UserServiceUserResponse user;
		try {
			user = restClient.get()
					.uri("/api/users/{id}", userId)
					.retrieve()
					.body(UserServiceUserResponse.class);
		} catch (RestClientException exception) {
			throw new RecipientUserLookupException(userId, exception);
		}

		if (user == null || user.mail() == null || user.mail().isBlank()) {
			throw new RecipientUserLookupException(
					userId,
					new IllegalStateException("User Service returned no recipient email"));
		}

		return user.mail();
	}
}
