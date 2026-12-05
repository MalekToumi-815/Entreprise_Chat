package com.chat.chat_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.chat.chat_service.filter.InternalSecretFilter;
import com.chat.chat_service.filter.UserIdPrincipalFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			InternalSecretFilter internalSecretFilter,
			UserIdPrincipalFilter userIdPrincipalFilter) throws Exception {
		http.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
				.addFilterBefore(internalSecretFilter, UsernamePasswordAuthenticationFilter.class)
				.addFilterAfter(userIdPrincipalFilter, InternalSecretFilter.class);
		return http.build();
	}
}
