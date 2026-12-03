package com.chat.gateway_service.exception;

import java.net.ConnectException;
import java.net.URI;
import java.util.concurrent.TimeoutException;

import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponse;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.server.ServerWebExchange;

import tools.jackson.databind.ObjectMapper;

import reactor.core.publisher.Mono;

@Component
@Order(-2)
public class GatewayExceptionHandler implements ErrorWebExceptionHandler {

	private final ObjectMapper objectMapper;

	public GatewayExceptionHandler(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	@Override
	public Mono<Void> handle(ServerWebExchange exchange, Throwable exception) {
		if (exchange.getResponse().isCommitted()) {
			return Mono.error(exception);
		}

		ErrorDescription error = describe(exception);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(error.status(), error.detail());
		problem.setTitle(error.title());
		problem.setInstance(URI.create(exchange.getRequest().getPath().value()));
		problem.setProperty("code", error.code());

		exchange.getResponse().setStatusCode(error.status());
		exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);

		return Mono.fromCallable(() -> objectMapper.writeValueAsBytes(problem))
				.flatMap(body -> exchange.getResponse()
						.writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body))));
	}

	private ErrorDescription describe(Throwable exception) {
		for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
			if (cause instanceof GatewayException gatewayException) {
				return new ErrorDescription(gatewayException.status(), gatewayException.title(),
						gatewayException.getMessage(), gatewayException.code());
			}
			if (cause instanceof TimeoutException) {
				return describe(new GatewayTimeoutException());
			}
			if (cause instanceof ConnectException || cause instanceof WebClientRequestException) {
				return describe(new ServiceUnavailableException());
			}
			if (cause instanceof ErrorResponse errorResponse) {
				return describeStatus(errorResponse.getStatusCode());
			}
		}

		return new ErrorDescription(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne",
				"Une erreur inattendue s'est produite.", "INTERNAL_ERROR");
	}

	private ErrorDescription describeStatus(HttpStatusCode status) {
		return switch (status.value()) {
			case 400 -> describe(new BadRequestException());
			case 401 -> describe(new UnauthenticatedException());
			case 403 -> describe(new ForbiddenException());
			case 404 -> describe(new RouteNotFoundException());
			case 429 -> describe(new RateLimitedException());
			case 503 -> describe(new ServiceUnavailableException());
			case 504 -> describe(new GatewayTimeoutException());
			default -> describeOtherStatus(status);
		};
	}

	private ErrorDescription describeOtherStatus(HttpStatusCode status) {
		if (status.is4xxClientError()) {
			return new ErrorDescription(status, "Requête rejetée", "La requête n'a pas pu être traitée.",
					"REQUEST_REJECTED");
		}
		return new ErrorDescription(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne",
				"Une erreur inattendue s'est produite.", "INTERNAL_ERROR");
	}

	private record ErrorDescription(HttpStatusCode status, String title, String detail, String code) {
	}
}
