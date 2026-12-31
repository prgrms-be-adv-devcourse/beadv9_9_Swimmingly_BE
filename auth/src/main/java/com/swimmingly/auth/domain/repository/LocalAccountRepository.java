package com.swimmingly.auth.domain.repository;

import com.swimmingly.auth.domain.model.LocalAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalAccountRepository extends JpaRepository<LocalAccount, Long> {

    // 아이디 중복 확인
    boolean existsByLoginId(String loginId);
}
