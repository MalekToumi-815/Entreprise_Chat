package com.chat.gateway_service.filter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;

import com.chat.gateway_service.exception.UnauthenticatedException;

import reactor.core.publisher.Mono;

@Component
public class AuthenticationFilter implements GlobalFilter, Ordered {

	private static final Logger log = LoggerFactory.getLogger(AuthenticationFilter.class);
	private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
	private static final String INTERNAL_SECRET_HEADER = "X-Internal-Secret";
	private static final String USER_ID_HEADER = "X_USER_ID";
	private static final String WEBSOCKET_PROTOCOL_HEADER = "Sec-WebSocket-Protocol";
	private static final String BEARER_SCHEME = "Bearer";

	private final WebClient authServiceClient;
	private final String internalSecret;

	public AuthenticationFilter(
			WebClient.Builder webClientBuilder,
			@Value("${auth-service.base-url}") String authServiceBaseUrl,
			@Value("${gateway.internal-secret}") String internalSecret) {
		if (internalSecret.isBlank()) {
			throw new IllegalArgumentException("The gateway internal secret must not be blank.");
		}
		this.authServiceClient = webClientBuilder.baseUrl(authServiceBaseUrl).build();
		this.internalSecret = internalSecret;
	}

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		String correlationId = UUID.randomUUID().toString();
		ServerHttpRequest request = addTrustedHeaders(exchange.getRequest(), correlationId, null);

		if (isPublicRoute(request)) {
			return chain.filter(exchange.mutate().request(request).build());
		}

		String token = extractToken(request);
		if (token == null) {
			log.warn("[{}] Authentication failed: missing token", correlationId);
			return Mono.error(new UnauthenticatedException());
		}

		return authServiceClient.post()
				.uri("/api/auth/validate")
				.header(CORRELATION_ID_HEADER, correlationId)
				.header(INTERNAL_SECRET_HEADER, internalSecret)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(Map.of("access_token", token))
				.exchangeToMono(response -> handleValidationResponse(exchange, chain, request, response,
						correlationId));
	}

	@Override
	public int getOrder() {
		return Ordered.HIGHEST_PRECEDENCE;
	}

	private Mono<Void> handleValidationResponse(
			ServerWebExchange exchange,
			GatewayFilterChain chain,
			ServerHttpRequest request,
			ClientResponse response,
			String correlationId) {
		if (!response.statusCode().is2xxSuccessful()) {
			log.warn("[{}] Auth service token validation returned status {}",
					correlationId, response.statusCode().value());
			return relayAuthError(exchange, response);
		}
		return response.bodyToMono(new ParameterizedTypeReference<Map<String, String>>() {
		})
				.doOnError(exception -> log.warn(
						"[{}] Auth service returned an invalid token validation response", correlationId))
				.switchIfEmpty(Mono.defer(() -> {
					log.warn("[{}] Auth service returned an empty token validation response", correlationId);
					return Mono.error(new IllegalStateException(
							"The auth service returned an empty token validation response."));
				}))
				.flatMap(validation -> {
					String userId = validation.get("user_id");
					if (userId == null || userId.isBlank()) {
						log.warn("[{}] Auth service token validation response did not contain a user ID",
								correlationId);
						return Mono.error(new IllegalStateException(
								"The auth service validation response did not contain a user ID."));
					}
					String normalizedUserId;
					try {
						normalizedUserId = UUID.fromString(userId).toString();
					} catch (IllegalArgumentException exception) {
						log.warn("[{}] Auth service token validation response contained an invalid user ID",
								correlationId);
						return Mono.error(exception);
					}
					ServerHttpRequest authenticatedRequest = addTrustedHeaders(
							request, correlationId, normalizedUserId);
					return chain.filter(exchange.mutate().request(authenticatedRequest).build());
				});
	}

	private Mono<Void> relayAuthError(ServerWebExchange exchange, ClientResponse response) {
		return response.bodyToMono(byte[].class)
				.defaultIfEmpty(new byte[0])
				.flatMap(body -> {
					exchange.getResponse().setStatusCode(response.statusCode());
					response.headers().contentType().ifPresent(
							contentType -> exchange.getResponse().getHeaders().setContentType(contentType));
					response.headers().header(HttpHeaders.WWW_AUTHENTICATE).stream().findFirst()
							.ifPresent(value -> exchange.getResponse().getHeaders()
									.set(HttpHeaders.WWW_AUTHENTICATE, value));
					if (body.length == 0) {
						return exchange.getResponse().setComplete();
					}
					return exchange.getResponse().writeWith(Mono.just(
							exchange.getResponse().bufferFactory().wrap(body)));
				});
	}

	private ServerHttpRequest addTrustedHeaders(
			ServerHttpRequest request,
			String correlationId,
			String userId) {
		return request.mutate()
				.headers(headers -> {
					headers.remove(USER_ID_HEADER);
					headers.set(CORRELATION_ID_HEADER, correlationId);
					headers.set(INTERNAL_SECRET_HEADER, internalSecret);
					if (userId != null) {
						headers.set(USER_ID_HEADER, userId);
					}
				})
				.build();
	}

	private boolean isPublicRoute(ServerHttpRequest request) {
		String path = request.getPath().value();
		return path.equals("/api/auth/login")
				|| path.equals("/api/auth/signup")
				|| path.equals("/api/auth/refresh");
	}

	private String extractToken(ServerHttpRequest request) {
		if (isWebSocketRequest(request)) {
			return extractWebSocketToken(request.getHeaders().get(WEBSOCKET_PROTOCOL_HEADER));
		}
		return extractBearerToken(request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION));
	}

	private boolean isWebSocketRequest(ServerHttpRequest request) {
		return "websocket".equalsIgnoreCase(request.getHeaders().getUpgrade());
	}

	private String extractWebSocketToken(List<String> protocols) {
		if (protocols == null) {
			return null;
		}
		List<String> values = protocols.stream()
				.flatMap(protocol -> List.of(protocol.split(",")).stream())
				.map(String::trim)
				.toList();
		for (int index = 0; index < values.size() - 1; index++) {
			if (BEARER_SCHEME.equalsIgnoreCase(values.get(index))) {
				String token = values.get(index + 1);
				return token.isEmpty() ? null : token;
			}
		}
		return null;
	}

	private String extractBearerToken(String authorization) {
		if (authorization == null || authorization.length() <= BEARER_SCHEME.length() + 1
				|| !authorization.regionMatches(true, 0, BEARER_SCHEME, 0, BEARER_SCHEME.length())
				|| authorization.charAt(BEARER_SCHEME.length()) != ' ') {
			return null;
		}
		String token = authorization.substring(BEARER_SCHEME.length() + 1).trim();
		return token.isEmpty() ? null : token;
	}
}
