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

/**
 * 본인인증 사용 기록.
 */
@Entity
@Table(name = "identity_verification")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdentityVerification {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// User 모듈의 ID (누가 사용했는지)
	@Column(nullable = false, updatable = false)
	private Long userId;

	// 본인 인증 결과 식별자 (어떤 인증 결과인지)
	@Column(nullable = false, updatable = false, unique = true, length = 100)
	private String receiptId;

	// (언제 사용했는지)
	@Column(nullable = false, updatable = false)
	private Instant usedAt;
}
