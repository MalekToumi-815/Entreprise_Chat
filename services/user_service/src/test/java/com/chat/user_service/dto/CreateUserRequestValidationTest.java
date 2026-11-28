package com.chat.user_service.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.Test;

class CreateUserRequestValidationTest {

	private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

	@Test
	void acceptsValidUserDetails() {
		CreateUserRequest request = new CreateUserRequest("malek", "malek@example.com", "password123");

		assertTrue(validator.validate(request).isEmpty());
	}

	@Test
	void rejectsMissingOrInvalidUserDetails() {
		CreateUserRequest request = new CreateUserRequest("  ", "not-an-email", "short");
		Set<String> invalidFields = validator.validate(request).stream()
				.map(violation -> violation.getPropertyPath().toString())
				.collect(Collectors.toSet());

		assertTrue(invalidFields.containsAll(Set.of("nickname", "mail", "password")));
	}

	@Test
	void acceptsUpdateWithoutChangingPassword() {
		UpdateUserRequest request = new UpdateUserRequest("malek", "malek@example.com", null, null);

		assertTrue(validator.validate(request).isEmpty());
	}

	@Test
	void acceptsUpdateWithBothPasswords() {
		UpdateUserRequest request = new UpdateUserRequest(
				"malek", "malek@example.com", "currentPass123", "newPassword123");

		assertTrue(validator.validate(request).isEmpty());
	}

	@Test
	void rejectsUpdateWithOnlyOnePassword() {
		UpdateUserRequest request = new UpdateUserRequest("malek", "malek@example.com", null, "newPassword123");

		assertFalse(validator.validate(request).isEmpty());
	}
}
