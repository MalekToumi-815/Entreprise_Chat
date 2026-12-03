package com.chat.gateway_service;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
		"auth-service.base-url=http://localhost:18081",
		"gateway.internal-secret=test-internal-secret",
		"user-service.base-url=http://localhost:18082",
		"chat-service.base-url=http://localhost:18083",
		"notification-service.base-url=http://localhost:18084"
})
class GatewayServiceApplicationTests {

	@Autowired
	@Qualifier("customRoutes")
	private RouteLocator gatewayRoutes;

	@Test
	void routesRequestsToConfiguredServices() {
		Map<String, Route> routes = gatewayRoutes.getRoutes()
				.collectMap(Route::getId)
				.block(Duration.ofSeconds(5));

		assertThat(routes).containsOnlyKeys(
				"auth-service",
				"user-service",
				"chat-service",
				"notification-service");
		assertThat(routes.get("auth-service").getUri()).isEqualTo(URI.create("http://localhost:18081"));
		assertThat(routes.get("user-service").getUri()).isEqualTo(URI.create("http://localhost:18082"));
		assertThat(routes.get("chat-service").getUri()).isEqualTo(URI.create("http://localhost:18083"));
		assertThat(routes.get("notification-service").getUri()).isEqualTo(URI.create("http://localhost:18084"));

		assertRouteMatches(routes.get("auth-service"), "/api/auth/login");
		assertRouteMatches(routes.get("user-service"), "/api/users/123");
		assertRouteMatches(routes.get("chat-service"), "/api/chats/123");
		assertRouteMatches(routes.get("notification-service"), "/api/notifications/123");
		assertRouteDoesNotMatch(routes.get("auth-service"), "/api/users/123");
	}

	private void assertRouteMatches(Route route, String path) {
		assertThat(matches(route, path)).isTrue();
	}

	private void assertRouteDoesNotMatch(Route route, String path) {
		assertThat(matches(route, path)).isFalse();
	}

	private boolean matches(Route route, String path) {
		MockServerWebExchange exchange = MockServerWebExchange.from(
				MockServerHttpRequest.get(path).build());
		return Boolean.TRUE.equals(Mono.from(route.getPredicate().apply(exchange))
				.block(Duration.ofSeconds(5)));
	}
}
