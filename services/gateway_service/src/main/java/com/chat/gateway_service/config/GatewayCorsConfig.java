package com.chat.gateway_service.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

@Configuration(proxyBeanMethods = false)
public class GatewayCorsConfig {

	@Bean
	public CorsWebFilter corsWebFilter(
			@Value("${gateway.cors.allowed-origins}") String allowedOriginsProperty) {
		List<String> allowedOrigins = Arrays.stream(allowedOriginsProperty.split(","))
				.map(String::trim)
				.filter(origin -> !origin.isBlank())
				.toList();

		CorsConfiguration corsConfiguration = new CorsConfiguration();
		corsConfiguration.setAllowedOrigins(allowedOrigins);
		corsConfiguration.setAllowedMethods(List.of("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		corsConfiguration.setAllowedHeaders(List.of(
				"Authorization",
				"Content-Type",
				"Accept",
				"X-Correlation-Id",
				"X_USER_ID"));
		corsConfiguration.setExposedHeaders(List.of("X-Correlation-Id"));
		corsConfiguration.setAllowCredentials(false);
		corsConfiguration.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", corsConfiguration);
		return new CorsWebFilter(source);
	}
}
