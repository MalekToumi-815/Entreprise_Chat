package com.chat.gateway_service.exception;

import org.springframework.http.HttpStatus;

public class UnauthenticatedException extends GatewayException {

	public UnauthenticatedException() {
		super(HttpStatus.UNAUTHORIZED, "Non authentifié", "L'authentification est requise.", "UNAUTHENTICATED");
	}
}
