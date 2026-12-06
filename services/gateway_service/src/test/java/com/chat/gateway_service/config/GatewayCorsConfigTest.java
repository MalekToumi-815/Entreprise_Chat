package com.chat.gateway_service.config;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayCorsConfigTest {

	@Test
	void allowsRequestsFromAnyOrigin() {
		var corsConfiguration = new GatewayCorsConfig().corsConfiguration();
		List<String> origins = List.of(
				"https://example.test",
				"http://192.168.1.25:5173");

		for (String origin : origins) {
			assertThat(corsConfiguration.checkOrigin(origin)).isEqualTo(origin);
		}
	}
}
