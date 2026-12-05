package com.chat.notification_service.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.chat.notification_service.exception.RecipientUserLookupException;

class UserServiceClientTest {

	@Test
	void fetchesMailFromUserServiceByRecipientId() {
		UUID userId = UUID.randomUUID();
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		UserServiceClient client = new UserServiceClient(
				builder, "http://user-service", "test-internal-shared-secret");

		server.expect(requestTo("http://user-service/api/users/" + userId))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess(
						"{\"id\":\"" + userId + "\",\"nickname\":\"alice\",\"mail\":\"alice@example.test\"}",
						MediaType.APPLICATION_JSON));

		assertThat(client.getMail(userId)).isEqualTo("alice@example.test");
		server.verify();
	}

	@Test
	void translatesUserServiceFailuresToRecipientLookupException() {
		UUID userId = UUID.randomUUID();
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		UserServiceClient client = new UserServiceClient(
				builder, "http://user-service", "test-internal-shared-secret");

		server.expect(requestTo("http://user-service/api/users/" + userId))
				.andRespond(withServerError());

		assertThatThrownBy(() -> client.getMail(userId))
				.isInstanceOf(RecipientUserLookupException.class);
		server.verify();
	}
}
