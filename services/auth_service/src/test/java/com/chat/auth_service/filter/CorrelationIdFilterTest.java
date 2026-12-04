package com.chat.auth_service.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelationIdFilterTest {

	private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
	private static final String CORRELATION_ID_MDC_KEY = "correlationId";

	private final CorrelationIdFilter filter = new CorrelationIdFilter();

	@AfterEach
	void clearMdc() {
		MDC.remove(CORRELATION_ID_MDC_KEY);
	}

	@Test
	void propagatesIncomingIdAndRemovesItFromMdcAfterTheRequest() throws Exception {
		String correlationId = UUID.randomUUID().toString();
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/login");
		request.addHeader(CORRELATION_ID_HEADER, correlationId);
		MockHttpServletResponse response = new MockHttpServletResponse();
		AtomicReference<String> mdcValueDuringRequest = new AtomicReference<>();

		filter.doFilter(request, response, (servletRequest, servletResponse) ->
				mdcValueDuringRequest.set(MDC.get(CORRELATION_ID_MDC_KEY)));

		assertThat(response.getHeader(CORRELATION_ID_HEADER)).isEqualTo(correlationId);
		assertThat(mdcValueDuringRequest.get()).isEqualTo(correlationId);
		assertThat(MDC.get(CORRELATION_ID_MDC_KEY)).isNull();
	}

	@Test
	void generatesAnIdWhenTheIncomingHeaderIsBlank() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/signup");
		request.addHeader(CORRELATION_ID_HEADER, " ");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, (servletRequest, servletResponse) -> {
		});

		assertThat(UUID.fromString(response.getHeader(CORRELATION_ID_HEADER))).isNotNull();
		assertThat(MDC.get(CORRELATION_ID_MDC_KEY)).isNull();
	}

	@Test
	void removesCorrelationIdFromMdcWhenTheChainThrows() {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/validate");
		MockHttpServletResponse response = new MockHttpServletResponse();
		FilterChain failingChain = (servletRequest, servletResponse) -> {
			throw new IOException("request failed");
		};

		assertThatThrownBy(() -> filter.doFilter(request, response, failingChain))
				.isInstanceOf(IOException.class);
		assertThat(MDC.get(CORRELATION_ID_MDC_KEY)).isNull();
	}
}
