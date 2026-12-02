package com.chat.chat_service.entity;

import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class ChatUser {

	@Column(name = "user_id", nullable = false)
	private UUID id;

	@Column(nullable = false, length = 50)
	private String nickname;

	protected ChatUser() {
	}

	public ChatUser(UUID id, String nickname) {
		this.id = Objects.requireNonNull(id, "User id is required.");
		this.nickname = Objects.requireNonNull(nickname, "Nickname is required.");
	}

	public UUID getId() {
		return id;
	}

	public String getNickname() {
		return nickname;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof ChatUser chatUser)) {
			return false;
		}
		return id != null && id.equals(chatUser.id);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(id);
	}
}
