package com.chat.gateway_service.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.ConnectException;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = "gateway.internal-secret=test-internal-secret")
class GatewayExceptionHandlerTest {

	@Autowired
	private GatewayExceptionHandler handler;

	@Test
	void mapsGatewayExceptionsToProblemDetails() {
		assertProblem(new BadRequestException(), HttpStatus.BAD_REQUEST, "BAD_REQUEST");
		assertProblem(new UnauthenticatedException(), HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED");
		assertProblem(new ForbiddenException(), HttpStatus.FORBIDDEN, "FORBIDDEN");
		assertProblem(new RouteNotFoundException(), HttpStatus.NOT_FOUND, "ROUTE_NOT_FOUND");
		assertProblem(new RateLimitedException(), HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED");
		assertProblem(new ServiceUnavailableException(), HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE");
		assertProblem(new GatewayTimeoutException(), HttpStatus.GATEWAY_TIMEOUT, "GATEWAY_TIMEOUT");
	}

	@Test
	void mapsDownstreamConnectionFailureToServiceUnavailable() {
		assertProblem(new RuntimeException(new ConnectException()), HttpStatus.SERVICE_UNAVAILABLE,
				"SERVICE_UNAVAILABLE");
	}

	@Test
	void mapsDownstreamTimeoutToGatewayTimeout() {
		assertProblem(new RuntimeException(new TimeoutException()), HttpStatus.GATEWAY_TIMEOUT, "GATEWAY_TIMEOUT");
	}

	@Test
	void mapsFrameworkClientErrorsToProblemDetails() {
		assertProblem(new ResponseStatusException(HttpStatus.BAD_REQUEST), HttpStatus.BAD_REQUEST, "BAD_REQUEST");
	}

	private void assertProblem(Throwable exception, HttpStatus status, String code) {
		MockServerWebExchange exchange = MockServerWebExchange.from(
				MockServerHttpRequest.get("/api/test?access_token=secret").build());

		handler.handle(exchange, exception).block();

		assertEquals(status, exchange.getResponse().getStatusCode());
		assertEquals(MediaType.APPLICATION_PROBLEM_JSON, exchange.getResponse().getHeaders().getContentType());
		String body = exchange.getResponse().getBodyAsString().block();
		assertTrue(body.contains("\"code\":\"" + code + "\""));
		assertFalse(body.contains("secret"));
	}
}
