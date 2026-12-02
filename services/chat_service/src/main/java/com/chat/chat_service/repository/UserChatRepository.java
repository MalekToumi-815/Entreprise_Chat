package com.chat.chat_service.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.chat.chat_service.entity.UserChat;

public interface UserChatRepository extends JpaRepository<UserChat, UUID> {
}
