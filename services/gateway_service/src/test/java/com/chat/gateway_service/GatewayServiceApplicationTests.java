package com.chat.gateway_service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ProblemDetail;

import com.chat.gateway_service.exception.BadRequestException;
import com.chat.gateway_service.exception.ForbiddenException;
import com.chat.gateway_service.exception.GatewayExceptionHandler;
import com.chat.gateway_service.exception.GatewayTimeoutException;
import com.chat.gateway_service.exception.RateLimitedException;
import com.chat.gateway_service.exception.RouteNotFoundException;
import com.chat.gateway_service.exception.ServiceUnavailableException;
import com.chat.gateway_service.exception.UnauthenticatedException;

@Tag("spring-boot")
@SpringBootTest
class GatewayServiceApplicationTests {

	@Autowired
	private GatewayExceptionHandler exceptionHandler;

	@Test
	void contextLoads() {
	}

	@Test
	void createsProblemDetailsForGatewayExceptions() {
		List<ProblemDetail> problems = List.of(
				exceptionHandler.handleBadRequest(new BadRequestException()),
				exceptionHandler.handleUnauthenticated(new UnauthenticatedException()),
				exceptionHandler.handleForbidden(new ForbiddenException()),
				exceptionHandler.handleRouteNotFound(new RouteNotFoundException()),
				exceptionHandler.handleRateLimited(new RateLimitedException()),
				exceptionHandler.handleServiceUnavailable(new ServiceUnavailableException()),
				exceptionHandler.handleGatewayTimeout(new GatewayTimeoutException()));
		List<Integer> statuses = List.of(400, 401, 403, 404, 429, 503, 504);
		List<String> codes = List.of("BAD_REQUEST", "UNAUTHENTICATED", "FORBIDDEN", "ROUTE_NOT_FOUND",
				"RATE_LIMITED", "SERVICE_UNAVAILABLE", "GATEWAY_TIMEOUT");

		for (int index = 0; index < problems.size(); index++) {
			assertEquals(statuses.get(index).intValue(), problems.get(index).getStatus());
			assertEquals(codes.get(index), problems.get(index).getProperties().get("code"));
		}
	}
}
