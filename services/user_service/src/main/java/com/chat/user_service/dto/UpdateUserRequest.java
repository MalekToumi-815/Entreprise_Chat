package com.chat.user_service.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
		@NotBlank
		@Size(min = 3, max = 50)
		String nickname,

		@NotBlank
		@Email
		@Size(max = 254)
		String mail,

		@Size(min = 1, max = 100)
		@Pattern(regexp = "(?s).*\\S.*")
		String oldPassword,

		@Size(min = 8, max = 100)
		@Pattern(regexp = "(?s).*\\S.*")
		String newPassword) {

		@AssertTrue(message = "Old and new passwords must be provided together.")
		public boolean isPasswordChangeValid() {
			boolean oldPasswordProvided = oldPassword != null && !oldPassword.isBlank();
			boolean newPasswordProvided = newPassword != null && !newPassword.isBlank();
			return oldPasswordProvided == newPasswordProvided;
		}
}
