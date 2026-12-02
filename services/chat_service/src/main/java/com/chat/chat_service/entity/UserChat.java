package com.chat.chat_service.entity;

import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_chat_projection")
public class UserChat {

	@Id
	@Column(name = "user_id")
	private UUID id;

	@Column(nullable = false, length = 50)
	private String nickname;

	protected UserChat() {
	}

	public UserChat(UUID id, String nickname) {
		this.id = Objects.requireNonNull(id, "User id is required.");
		setNickname(nickname);
	}

	public UUID getId() {
		return id;
	}

	public String getNickname() {
		return nickname;
	}

	public void setNickname(String nickname) {
		if (nickname == null || nickname.isBlank()) {
			throw new IllegalArgumentException("Nickname is required.");
		}
		this.nickname = nickname.trim();
	}
}
