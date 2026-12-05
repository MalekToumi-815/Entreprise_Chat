package com.chat.auth_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
public class UserServiceClientConfiguration {

	@Bean
	RestClient userServiceRestClient(
			@Value("${user-service.base-url}") String baseUrl,
			@Value("${internal.shared-secret}") String internalSecret) {
		if (internalSecret.isBlank()) {
			throw new IllegalArgumentException("The internal shared secret must not be blank.");
		}
		return RestClient.builder()
				.baseUrl(baseUrl)
				.defaultHeader("X-Internal-Secret", internalSecret)
				.build();
	}
}
