package com.chat.auth_service.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.chat.auth_service.entity.Auth;

public interface AuthRepository extends JpaRepository<Auth, UUID> {

	Optional<Auth> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);
}
