package com.chat.user_service.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.annotation.DirtiesContext;

import com.chat.user_service.entity.User;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class UserRepositoryTest {

	@ServiceConnection
	@Container
	private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
			.withDatabaseName("user_service_test")
			.withUsername("test")
			.withPassword("test");

	@Autowired
	private UserRepository userRepository;

	@Test
	void savesAndFindsUserByIdNicknameAndMail() {
		User savedUser = userRepository.saveAndFlush(
				new User("test-user", "Test.User@example.com", "encoded-password"));

		assertThat(savedUser.getId()).isNotNull();
		assertThat(userRepository.findById(savedUser.getId()))
				.hasValueSatisfying(user -> assertThat(user.getNickname()).isEqualTo("test-user"));
		assertThat(userRepository.findByNickname("test-user")).isPresent();
		assertThat(userRepository.findByMailIgnoreCase("TEST.USER@EXAMPLE.COM"))
				.hasValueSatisfying(user -> assertThat(user.getMail()).isEqualTo("test.user@example.com"));
	}

	@Test
	void checksExistingValuesExcludingCurrentUserDuringUpdate() {
		User currentUser = userRepository.saveAndFlush(
				new User("current-user", "current@example.com", "encoded-password"));
		User otherUser = userRepository.saveAndFlush(
				new User("other-user", "other@example.com", "encoded-password"));

		assertThat(userRepository.existsByNickname("other-user")).isTrue();
		assertThat(userRepository.existsByMailIgnoreCase("OTHER@example.com")).isTrue();
		assertThat(userRepository.existsByNicknameAndIdNot("other-user", currentUser.getId())).isTrue();
		assertThat(userRepository.existsByMailIgnoreCaseAndIdNot("OTHER@example.com", currentUser.getId())).isTrue();
		assertThat(userRepository.existsByNicknameAndIdNot(otherUser.getNickname(), otherUser.getId())).isFalse();
		assertThat(userRepository.existsByMailIgnoreCaseAndIdNot(otherUser.getMail(), otherUser.getId())).isFalse();
	}
}
