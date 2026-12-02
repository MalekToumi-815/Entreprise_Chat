package com.chat.chat_service.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.chat.chat_service.entity.Chat;

public interface ChatRepository extends JpaRepository<Chat, UUID> {

	@Query("""
			SELECT DISTINCT c FROM Chat c
			JOIN c.users u
			WHERE u.id = :userId
			""")
	List<Chat> findAllByUserId(@Param("userId") UUID userId);
}
