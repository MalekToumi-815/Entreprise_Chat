package com.chat.gateway_service.filter;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
public class GatewayLoggingFilter implements GlobalFilter, Ordered {

	private static final Logger log = LoggerFactory.getLogger(GatewayLoggingFilter.class);
	private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
	private static final String USER_ID_HEADER = "X_USER_ID";
	private static final String ANONYMOUS_USER = "anonymous";

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		ServerHttpRequest request = exchange.getRequest();
		String correlationId = request.getHeaders().getFirst(CORRELATION_ID_HEADER);
		String userId = request.getHeaders().getFirst(USER_ID_HEADER);
		if (userId == null || userId.isBlank()) {
			userId = ANONYMOUS_USER;
		}

		URI targetEndpoint = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
		Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
		if (targetEndpoint == null && route != null) {
			targetEndpoint = route.getUri();
		}
		String routeId = route == null ? "unknown" : route.getId();
		String clientIp = getClientIp(request);
		long startTime = System.nanoTime();

		log.info("[{}] gateway request userId={} method={} path={} target={} routeId={} clientIp={}",
				correlationId, userId, request.getMethod(), request.getPath().value(),
				targetEndpoint, routeId, clientIp);

		String loggedUserId = userId;
		return chain.filter(exchange)
				.doFinally(signalType -> logResponse(exchange, correlationId, loggedUserId, startTime));
	}

	@Override
	public int getOrder() {
		return Ordered.HIGHEST_PRECEDENCE + 1;
	}

	private void logResponse(
			ServerWebExchange exchange,
			String correlationId,
			String userId,
			long startTime) {
		HttpStatusCode status = exchange.getResponse().getStatusCode();
		String statusCode = status == null ? "unknown" : Integer.toString(status.value());
		long durationMs = (System.nanoTime() - startTime) / 1_000_000;

		String message = "[{}] gateway response userId={} status={} durationMs={}";
		if (status == null) {
			log.warn(message, correlationId, userId, statusCode, durationMs);
		} else if (status.is2xxSuccessful() || status.is3xxRedirection()) {
			log.info(message, correlationId, userId, statusCode, durationMs);
		} else if (status.is4xxClientError()) {
			log.warn(message, correlationId, userId, statusCode, durationMs);
		} else {
			log.error(message, correlationId, userId, statusCode, durationMs);
		}
	}

	private String getClientIp(ServerHttpRequest request) {
		InetSocketAddress remoteAddress = request.getRemoteAddress();
		if (remoteAddress == null) {
			return "unknown";
		}
		InetAddress address = remoteAddress.getAddress();
		return address == null ? remoteAddress.getHostString() : address.getHostAddress();
	}
}
