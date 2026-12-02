package com.chat.auth_service.exception;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClientResponseException;

public class UserServiceException extends RuntimeException {

	private final HttpStatusCode status;
	private final MediaType contentType;
	private final byte[] responseBody;

	public UserServiceException(RestClientResponseException cause) {
		super("The user service returned an error response.", cause);
		this.status = cause.getStatusCode();
		HttpHeaders responseHeaders = cause.getResponseHeaders();
		this.contentType = responseHeaders == null ? null : responseHeaders.getContentType();
		this.responseBody = cause.getResponseBodyAsByteArray().clone();
	}

	public HttpStatusCode getStatus() {
		return status;
	}

	public MediaType getContentType() {
		return contentType;
	}

	public byte[] getResponseBody() {
		return responseBody.clone();
	}
}
