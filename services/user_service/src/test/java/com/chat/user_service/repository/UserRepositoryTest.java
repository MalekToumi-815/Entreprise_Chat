package com.chat.user_service.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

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

	@Test
	void searchesByOptionalNicknameAndMailFiltersWithPagination() {
		userRepository.saveAllAndFlush(List.of(
				new User("alice-one", "alice.one@example.com", "encoded-password"),
				new User("alice-two", "alice.two@example.com", "encoded-password"),
				new User("bob-one", "bob@example.com", "encoded-password")));

		Page<User> firstPage = userRepository.searchByFilters(
				"ALICE", "EXAMPLE.COM", PageRequest.of(0, 1, Sort.by("nickname")));
		Page<User> secondPage = userRepository.searchByFilters(
				"alice", "example.com", PageRequest.of(1, 1, Sort.by("nickname")));
		Page<User> mailOnly = userRepository.searchByFilters(
				null, "bob@", PageRequest.of(0, 10));

		assertThat(firstPage.getTotalElements()).isEqualTo(2);
		assertThat(firstPage.getContent()).extracting(User::getNickname).containsExactly("alice-one");
		assertThat(secondPage.getContent()).extracting(User::getNickname).containsExactly("alice-two");
		assertThat(mailOnly.getContent()).extracting(User::getNickname).containsExactly("bob-one");
	}
}
