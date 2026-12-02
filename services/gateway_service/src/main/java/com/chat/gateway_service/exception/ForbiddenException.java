package com.chat.gateway_service.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenException extends GatewayException {

	public ForbiddenException() {
		super(HttpStatus.FORBIDDEN, "Accès interdit", "Vous n'êtes pas autorisé à accéder à cette ressource.",
				"FORBIDDEN");
	}
}
