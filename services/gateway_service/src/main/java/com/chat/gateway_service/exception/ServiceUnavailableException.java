package com.chat.gateway_service.exception;

import org.springframework.http.HttpStatus;

public class ServiceUnavailableException extends GatewayException {

	public ServiceUnavailableException() {
		super(HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible",
				"Un service en aval est temporairement indisponible.", "SERVICE_UNAVAILABLE");
	}
}
