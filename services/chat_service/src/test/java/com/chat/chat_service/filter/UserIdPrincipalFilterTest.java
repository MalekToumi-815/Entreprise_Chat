package com.chat.chat_service.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.security.Principal;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class UserIdPrincipalFilterTest {

	private final UserIdPrincipalFilter filter = new UserIdPrincipalFilter();

	@Test
	void exposesHeaderValueAsRequestPrincipal() throws Exception {
		UUID userId = UUID.randomUUID();
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X_USER_ID", userId.toString());
		MockHttpServletResponse response = new MockHttpServletResponse();
		MockFilterChain chain = new MockFilterChain();

		filter.doFilter(request, response, chain);

		HttpServletRequest filteredRequest = (HttpServletRequest) chain.getRequest();
		Principal principal = filteredRequest.getUserPrincipal();
		assertThat(principal.getName()).isEqualTo(userId.toString());
		assertThat(filteredRequest.getRemoteUser()).isEqualTo(userId.toString());
	}

	@Test
	void rejectsMissingUserId() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();
		MockFilterChain chain = new MockFilterChain();

		filter.doFilter(new MockHttpServletRequest(), response, chain);

		assertThat(response.getStatus()).isEqualTo(401);
		assertThat(chain.getRequest()).isNull();
	}

	@Test
	void rejectsMalformedUserId() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X_USER_ID", "not-a-uuid");
		MockHttpServletResponse response = new MockHttpServletResponse();
		MockFilterChain chain = new MockFilterChain();

		filter.doFilter(request, response, chain);

		assertThat(response.getStatus()).isEqualTo(400);
		assertThat(chain.getRequest()).isNull();
	}
}
