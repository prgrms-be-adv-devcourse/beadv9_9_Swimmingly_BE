package com.swimmingly.auth.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * 일반 로그인 계정
 */
@Entity
@Table(name = "local_account")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LocalAccount {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// User 모듈의 ID
	@Column(nullable = false, updatable = false, unique = true)
	private Long userId;

	@Column(nullable = false, unique = true, length = 50)
	private String loginId;

	// BCrypt 해시
	@Column(nullable = false)
	private String passwordHash;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(nullable = false)
	private Instant updatedAt;

	// passwordHash에는 암호화된 값만 입력
	public static LocalAccount create(Long userId, String loginId, String passwordHash){
		LocalAccount localAccount = new LocalAccount();
		localAccount.userId = userId;
		localAccount.loginId = loginId;
		localAccount.passwordHash = passwordHash;

		return localAccount;
	}
}
