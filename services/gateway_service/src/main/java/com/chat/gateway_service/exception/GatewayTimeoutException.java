package com.chat.gateway_service.exception;

import org.springframework.http.HttpStatus;

public class GatewayTimeoutException extends GatewayException {

	public GatewayTimeoutException() {
		super(HttpStatus.GATEWAY_TIMEOUT, "Délai d'attente dépassé",
				"Un service en aval n'a pas répondu à temps.", "GATEWAY_TIMEOUT");
	}
}
