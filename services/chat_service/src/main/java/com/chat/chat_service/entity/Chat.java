package com.chat.chat_service.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "chats")
public class Chat {

	public enum Type {
		PRIVATE,
		GROUP
	}

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Type type;

	@Column(name = "admin_id", nullable = false)
	private UUID adminId;

	@Column(nullable = false, length = 100)
	private String title;

	@ElementCollection
	@CollectionTable(name = "chat_users", joinColumns = @JoinColumn(name = "chat_id"),
			indexes = @Index(name = "idx_chat_users_user_id_chat_id", columnList = "user_id, chat_id"),
			uniqueConstraints = @UniqueConstraint(
					name = "uk_chat_users_chat_user",
					columnNames = { "chat_id", "user_id" }))
	private Set<ChatUser> users = new HashSet<>();

	@OneToMany(mappedBy = "chat", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Message> messages = new ArrayList<>();

	protected Chat() {
	}

	public Chat(Type type, UUID adminId) {
		this.type = type;
		this.adminId = Objects.requireNonNull(adminId, "Admin id is required.");
		setTitle(type == Type.GROUP ? "Group chat" : "Private chat");
	}

	public Chat(Type type, UUID adminId, String title) {
		this.type = type;
		this.adminId = Objects.requireNonNull(adminId, "Admin id is required.");
		setTitle(title);
	}

	public UUID getId() {
		return id;
	}

	public Type getType() {
		return type;
	}

	public UUID getAdminId() {
		return adminId;
	}

	public String getTitle() {
		return title;
	}

	public Set<ChatUser> getUsers() {
		return users;
	}

	public List<Message> getMessages() {
		return messages;
	}

	public boolean addUser(ChatUser user) {
		return users.add(user);
	}

	public boolean removeUser(ChatUser user) {
		return users.remove(user);
	}

	public void addMessage(Message message) {
		messages.add(message);
		message.setChat(this);
	}

	public void setAdminId(UUID adminId) {
		Objects.requireNonNull(adminId, "Admin id is required.");
		if (users.stream().noneMatch(user -> user.getId().equals(adminId))) {
			throw new IllegalArgumentException("The chat admin must be a member.");
		}
		this.adminId = adminId;
	}

	public void setTitle(String title) {
		if (title == null || title.isBlank()) {
			throw new IllegalArgumentException("Chat title is required.");
		}
		this.title = title.trim();
	}
}
