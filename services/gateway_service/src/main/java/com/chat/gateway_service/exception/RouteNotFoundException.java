package com.chat.gateway_service.exception;

import org.springframework.http.HttpStatus;

public class RouteNotFoundException extends GatewayException {

	public RouteNotFoundException() {
		super(HttpStatus.NOT_FOUND, "Route introuvable", "La ressource demandée est introuvable.",
				"ROUTE_NOT_FOUND");
	}
}
