package com.chat.notification_service.filter;

import java.io.IOException;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);
	private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
	private static final String CORRELATION_ID_MDC_KEY = "correlationId";

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String correlationId = request.getHeader(CORRELATION_ID_HEADER);
		if (correlationId == null || correlationId.isBlank()) {
			correlationId = UUID.randomUUID().toString();
		}

		MDC.put(CORRELATION_ID_MDC_KEY, correlationId);
		long startTime = System.nanoTime();
		boolean failed = false;
		try {
			response.setHeader(CORRELATION_ID_HEADER, correlationId);
			log.info("notification request method={} path={}", request.getMethod(), request.getRequestURI());
			filterChain.doFilter(request, response);
		} catch (IOException | ServletException exception) {
			failed = true;
			log.error("Unhandled notification-service request exception for method={} path={}",
					request.getMethod(), request.getRequestURI(), exception);
			throw exception;
		} catch (RuntimeException exception) {
			failed = true;
			log.error("Unhandled notification-service request exception for method={} path={}",
					request.getMethod(), request.getRequestURI(), exception);
			throw exception;
		} finally {
			try {
				if (!failed) {
					logResponse(request, response, startTime);
				}
			} finally {
				MDC.remove(CORRELATION_ID_MDC_KEY);
			}
		}
	}

	private void logResponse(
			HttpServletRequest request,
			HttpServletResponse response,
			long startTime) {
		int status = response.getStatus();
		long durationMs = (System.nanoTime() - startTime) / 1_000_000;
		String message = "notification response method={} path={} status={} durationMs={}";
		if (status >= 200 && status < 400) {
			log.info(message, request.getMethod(), request.getRequestURI(), status, durationMs);
		} else if (status < 500) {
			log.warn(message, request.getMethod(), request.getRequestURI(), status, durationMs);
		} else {
			log.error(message, request.getMethod(), request.getRequestURI(), status, durationMs);
		}
	}
}
