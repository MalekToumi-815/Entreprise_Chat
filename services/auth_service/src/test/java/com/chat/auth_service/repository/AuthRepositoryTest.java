package com.chat.auth_service.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import com.chat.auth_service.entity.Auth;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class AuthRepositoryTest {

	@Autowired
	private AuthRepository authRepository;

	@Test
	void savesAndFindsCredentialsByCaseInsensitiveEmail() {
		Auth savedAuth = authRepository.saveAndFlush(
				new Auth("Test.User@example.com", "encoded-password"));

		assertThat(savedAuth.getId()).isNotNull();
		assertThat(savedAuth.getEmail()).isEqualTo("test.user@example.com");
		assertThat(authRepository.findByEmailIgnoreCase("TEST.USER@EXAMPLE.COM"))
				.hasValueSatisfying(auth -> assertThat(auth.getPasswordHash()).isEqualTo("encoded-password"));
		assertThat(authRepository.existsByEmailIgnoreCase("TEST.USER@EXAMPLE.COM")).isTrue();
		assertThat(authRepository.existsByEmailIgnoreCase("missing@example.com")).isFalse();
	}
}
