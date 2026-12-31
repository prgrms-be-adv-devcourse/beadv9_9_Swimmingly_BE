package com.swimmingly.user.domain.repository;

import com.swimmingly.user.domain.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    // 닉네임 중복 확인
    boolean existsByNickname(String nickname);

    // diHash 중복 확인
    boolean existsByDiHash(String diHash);
}
