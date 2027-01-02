package com.swimmingly.auth.domain.repository;

import com.swimmingly.auth.domain.model.LocalAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LocalAccountRepository extends JpaRepository<LocalAccount, Long> {

	// 아이디 중복 확인
	boolean existsByLoginId(String loginId);

	// 로그인 아이디로 계정 조회
	Optional<LocalAccount> findByLoginId(String loginId);
}
