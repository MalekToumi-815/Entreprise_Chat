package com.chat.gateway_service.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

class AuthenticationFilterTest {

	private static final String INTERNAL_SECRET = "test-internal-secret";
	private static final UUID USER_ID = UUID.fromString("6b92422e-5ceb-4e98-8e74-a4d25ab4beba");

	@Test
	void forwardsPublicLoginWithCorrelationIdAndInternalSecretWithoutValidation() {
		AuthenticationFilter filter = newFilter(request -> {
			throw new AssertionError("Public routes must not validate a token.");
		});
		AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();
		MockServerWebExchange exchange = MockServerWebExchange.from(
				MockServerHttpRequest.post("/api/auth/login").build());

		filter.filter(exchange, forwarded -> {
			forwardedExchange.set(forwarded);
			return Mono.empty();
		}).block();

		assertThat(forwardedExchange.get()).isNotNull();
		assertThat(forwardedExchange.get().getRequest().getHeaders().getFirst("X-Correlation-Id"))
				.satisfies(value -> assertThat(UUID.fromString(value)).isNotNull());
		assertThat(forwardedExchange.get().getRequest().getHeaders().getFirst("X-Internal-Secret"))
				.isEqualTo(INTERNAL_SECRET);
		assertThat(forwardedExchange.get().getRequest().getHeaders().getFirst("X_USER_ID")).isNull();
	}

	@Test
	void forwardsRefreshWithoutValidatingAnAccessToken() {
		AuthenticationFilter filter = newFilter(request -> {
			throw new AssertionError("Refresh must not validate an access token.");
		});
		AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();
		MockServerWebExchange exchange = MockServerWebExchange.from(
				MockServerHttpRequest.post("/api/auth/refresh")
						.contentType(MediaType.APPLICATION_JSON)
						.body("{\"refresh_token\":\"refresh-token\"}"));

		filter.filter(exchange, forwarded -> {
			forwardedExchange.set(forwarded);
			return Mono.empty();
		}).block();

		assertThat(forwardedExchange.get()).isNotNull();
		assertThat(forwardedExchange.get().getRequest().getHeaders().getFirst("X-Internal-Secret"))
				.isEqualTo(INTERNAL_SECRET);
		assertThat(forwardedExchange.get().getRequest().getHeaders().getFirst("X_USER_ID")).isNull();
	}

	@Test
	void validatesBearerTokenAndForwardsTheUserIdAndTrustedHeaders() {
		AuthenticationFilter filter = newFilter(request -> Mono.just(ClientResponse.create(HttpStatus.OK)
				.header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
				.body("{\"user_id\":\"" + USER_ID + "\"}")
				.build()));
		AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();
		MockServerWebExchange exchange = MockServerWebExchange.from(
				MockServerHttpRequest.get("/api/chats")
						.header(HttpHeaders.AUTHORIZATION, "Bearer access-token")
						.header("X_USER_ID", "spoofed-user-id")
						.header("X-Internal-Secret", "spoofed-secret")
						.build());

		filter.filter(exchange, forwarded -> {
			forwardedExchange.set(forwarded);
			return Mono.empty();
		}).block();

		assertThat(forwardedExchange.get()).isNotNull();
		HttpHeaders headers = forwardedExchange.get().getRequest().getHeaders();
		assertThat(headers.getFirst("X_USER_ID")).isEqualTo(USER_ID.toString());
		assertThat(headers.getFirst("X-Internal-Secret")).isEqualTo(INTERNAL_SECRET);
		assertThat(UUID.fromString(headers.getFirst("X-Correlation-Id"))).isNotNull();
	}

	@Test
	void extractsBearerTokenFromWebSocketSubprotocolList() {
		AtomicReference<String> validatedRequestPath = new AtomicReference<>();
		AtomicReference<String> validationCorrelationId = new AtomicReference<>();
		AtomicReference<String> validationSecret = new AtomicReference<>();
		AuthenticationFilter filter = newFilter(request -> {
			validatedRequestPath.set(request.url().getPath());
			validationCorrelationId.set(request.headers().getFirst("X-Correlation-Id"));
			validationSecret.set(request.headers().getFirst("X-Internal-Secret"));
			return Mono.just(ClientResponse.create(HttpStatus.OK)
					.header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
					.body("{\"user_id\":\"" + USER_ID + "\"}")
					.build());
		});
		MockServerWebExchange exchange = MockServerWebExchange.from(
				MockServerHttpRequest.get("/api/chats")
						.header(HttpHeaders.UPGRADE, "websocket")
						.header("Sec-WebSocket-Protocol", "chat, Bearer, websocket-token")
						.build());

		filter.filter(exchange, ignored -> Mono.empty()).block();

		assertThat(validatedRequestPath).hasValue("/api/auth/validate");
		assertThat(UUID.fromString(validationCorrelationId.get())).isNotNull();
		assertThat(validationSecret).hasValue(INTERNAL_SECRET);
	}

	@Test
	void relaysAuthValidationErrorWithoutForwardingRequest() {
		String problem = "{\"title\":\"Token validation failed\",\"code\":\"INVALID_TOKEN\"}";
		AuthenticationFilter filter = newFilter(request -> Mono.just(ClientResponse.create(HttpStatus.UNAUTHORIZED)
				.header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE)
				.body(problem)
				.build()));
		MockServerWebExchange exchange = MockServerWebExchange.from(
				MockServerHttpRequest.get("/api/chats")
						.header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token")
						.build());

		filter.filter(exchange, ignored -> {
			throw new AssertionError("Invalid tokens must not be forwarded.");
		}).block();

		assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
		assertThat(exchange.getResponse().getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(exchange.getResponse().getBodyAsString().block()).isEqualTo(problem);
	}

	private AuthenticationFilter newFilter(
			org.springframework.web.reactive.function.client.ExchangeFunction exchangeFunction) {
		WebClient.Builder builder = WebClient.builder().exchangeFunction(exchangeFunction);
		return new AuthenticationFilter(builder, "http://auth-service", INTERNAL_SECRET);
	}
}
