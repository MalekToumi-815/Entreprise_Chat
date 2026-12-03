package com.chat.gateway_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

public abstract class GatewayException extends RuntimeException {

	private final HttpStatusCode status;
	private final String title;
	private final String code;

	protected GatewayException(HttpStatus status, String title, String detail, String code) {
		super(detail);
		this.status = status;
		this.title = title;
		this.code = code;
	}

	public HttpStatusCode status() {
		return status;
	}

	public String title() {
		return title;
	}

	public String code() {
		return code;
	}
}
