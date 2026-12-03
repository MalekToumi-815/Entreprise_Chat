package com.chat.gateway_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GatewayRoutesConfig {

	@Bean
	public RouteLocator customRoutes(
			RouteLocatorBuilder builder,
			@Value("${auth-service.base-url}") String authServiceBaseUrl,
			@Value("${user-service.base-url}") String userServiceBaseUrl,
			@Value("${chat-service.base-url}") String chatServiceBaseUrl,
			@Value("${notification-service.base-url}") String notificationServiceBaseUrl) {
		return builder.routes()
				.route("auth-service", route -> route
						.path("/api/auth", "/api/auth/**")
						.uri(authServiceBaseUrl))
				.route("user-service", route -> route
						.path("/api/users", "/api/users/**")
						.uri(userServiceBaseUrl))
				.route("chat-service", route -> route
						.path("/api/chats", "/api/chats/**")
						.uri(chatServiceBaseUrl))
				.route("notification-service", route -> route
						.path("/api/notifications", "/api/notifications/**")
						.uri(notificationServiceBaseUrl))
				.build();
	}
}
