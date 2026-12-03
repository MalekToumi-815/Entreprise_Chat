package com.chat.notification_service.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.context.TestPropertySource;

import com.chat.notification_service.exception.RecipientUserLookupException;

@RestClientTest(UserServiceClient.class)
@TestPropertySource(properties = "user-service.base-url=http://user-service")
class UserServiceClientSliceTest {

	private static final String USER_SERVICE_URL = "http://user-service";

	@Autowired
	private UserServiceClient userServiceClient;

	@Autowired
	private MockRestServiceServer mockRestServiceServer;

	@Test
	void requestsUserByIdAndReturnsItsMail() {
		UUID userId = UUID.randomUUID();
		mockRestServiceServer.expect(requestTo(USER_SERVICE_URL + "/api/users/" + userId))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess(
						"{\"id\":\"" + userId + "\",\"nickname\":\"alice\",\"mail\":\"alice@example.test\"}",
						MediaType.APPLICATION_JSON));

		assertThat(userServiceClient.getMail(userId)).isEqualTo("alice@example.test");
		mockRestServiceServer.verify();
	}

	@Test
	void wrapsHttpFailuresAsRecipientLookupExceptions() {
		UUID userId = UUID.randomUUID();
		mockRestServiceServer.expect(requestTo(USER_SERVICE_URL + "/api/users/" + userId))
				.andRespond(withServerError());

		assertThatThrownBy(() -> userServiceClient.getMail(userId))
				.isInstanceOf(RecipientUserLookupException.class);
		mockRestServiceServer.verify();
	}
}
