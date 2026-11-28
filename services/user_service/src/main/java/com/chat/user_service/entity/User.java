package com.chat.user_service.entity;

import java.util.Locale;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "users", uniqueConstraints = {
		@UniqueConstraint(name = "uk_users_nickname", columnNames = "nickname"),
		@UniqueConstraint(name = "uk_users_mail", columnNames = "mail")
})
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, length = 50)
	private String nickname;

	@Column(nullable = false, length = 254)
	private String mail;

	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	protected User() {
	}

	public User(String nickname, String mail, String passwordHash) {
		setNickname(nickname);
		setMail(mail);
		this.passwordHash = passwordHash;
	}

	@PrePersist
	@PreUpdate
	private void normalizeFields() {
		if (nickname != null) {
			nickname = nickname.trim();
		}
		if (mail != null) {
			mail = mail.trim().toLowerCase(Locale.ROOT);
		}
	}

	public UUID getId() {
		return id;
	}

	public String getNickname() {
		return nickname;
	}

	public void setNickname(String nickname) {
		this.nickname = nickname == null ? null : nickname.trim();
	}

	public String getMail() {
		return mail;
	}

	public void setMail(String mail) {
		this.mail = mail == null ? null : mail.trim().toLowerCase(Locale.ROOT);
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}
}
