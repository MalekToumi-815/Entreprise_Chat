package com.chat.gateway_service.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends GatewayException {

	public BadRequestException() {
		super(HttpStatus.BAD_REQUEST, "Requête invalide", "La requête envoyée est invalide.", "BAD_REQUEST");
	}
}
