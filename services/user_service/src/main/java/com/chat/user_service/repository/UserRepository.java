package com.chat.user_service.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.chat.user_service.entity.User;

public interface UserRepository extends JpaRepository<User, UUID> {

	Optional<User> findByNickname(String nickname);

	Optional<User> findByMailIgnoreCase(String mail);

	boolean existsByNickname(String nickname);

	boolean existsByMailIgnoreCase(String mail);

	boolean existsByNicknameAndIdNot(String nickname, UUID id);

	boolean existsByMailIgnoreCaseAndIdNot(String mail, UUID id);
}
