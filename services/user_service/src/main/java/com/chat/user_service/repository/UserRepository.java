package com.chat.user_service.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.chat.user_service.entity.User;

public interface UserRepository extends JpaRepository<User, UUID> {

	Optional<User> findByNickname(String nickname);

	Optional<User> findByMailIgnoreCase(String mail);

	boolean existsByNickname(String nickname);

	boolean existsByMailIgnoreCase(String mail);

	boolean existsByNicknameAndIdNot(String nickname, UUID id);

	boolean existsByMailIgnoreCaseAndIdNot(String mail, UUID id);

	@Query("""
			SELECT u FROM User u
			WHERE (:nickname IS NULL OR LOWER(u.nickname) LIKE LOWER(CONCAT('%', CAST(:nickname AS string), '%')))
			AND (:mail IS NULL OR LOWER(u.mail) LIKE LOWER(CONCAT('%', CAST(:mail AS string), '%')))
			""")
	Page<User> searchByFilters(
			@Param("nickname") String nickname,
			@Param("mail") String mail,
			Pageable pageable);
}
