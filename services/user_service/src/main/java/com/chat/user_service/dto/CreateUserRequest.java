package com.chat.user_service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
		@NotBlank
		@Size(min = 3, max = 50)
		String nickname,

		@NotBlank
		@Email
		@Size(max = 254)
		String mail,

		@NotBlank
		@Size(min = 8, max = 100)
		String password) {
}
