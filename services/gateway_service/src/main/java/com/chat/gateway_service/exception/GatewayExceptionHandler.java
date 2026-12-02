package com.chat.gateway_service.exception;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GatewayExceptionHandler {

	@ExceptionHandler(BadRequestException.class)
	public ProblemDetail handleBadRequest(BadRequestException exception) {
		return problem(exception);
	}

	@ExceptionHandler(UnauthenticatedException.class)
	public ProblemDetail handleUnauthenticated(UnauthenticatedException exception) {
		return problem(exception);
	}

	@ExceptionHandler(ForbiddenException.class)
	public ProblemDetail handleForbidden(ForbiddenException exception) {
		return problem(exception);
	}

	@ExceptionHandler(RouteNotFoundException.class)
	public ProblemDetail handleRouteNotFound(RouteNotFoundException exception) {
		return problem(exception);
	}

	@ExceptionHandler(RateLimitedException.class)
	public ProblemDetail handleRateLimited(RateLimitedException exception) {
		return problem(exception);
	}

	@ExceptionHandler(ServiceUnavailableException.class)
	public ProblemDetail handleServiceUnavailable(ServiceUnavailableException exception) {
		return problem(exception);
	}

	@ExceptionHandler(GatewayTimeoutException.class)
	public ProblemDetail handleGatewayTimeout(GatewayTimeoutException exception) {
		return problem(exception);
	}

	private ProblemDetail problem(GatewayException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(exception.status(), exception.getMessage());
		problem.setTitle(exception.title());
		problem.setProperty("code", exception.code());
		return problem;
	}
}
