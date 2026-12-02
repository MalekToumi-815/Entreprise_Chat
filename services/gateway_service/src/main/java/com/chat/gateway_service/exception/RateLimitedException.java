package com.chat.gateway_service.exception;

import org.springframework.http.HttpStatus;

public class RateLimitedException extends GatewayException {

	public RateLimitedException() {
		super(HttpStatus.TOO_MANY_REQUESTS, "Trop de requêtes", "Veuillez réessayer plus tard.", "RATE_LIMITED");
	}
}
