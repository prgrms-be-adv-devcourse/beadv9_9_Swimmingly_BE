package com.swimmingly.user.domain.model;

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
  정산 계좌
 */
@Entity
@Table(name = "settlement_account")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SettlementAccount {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, updatable = false, unique = true)
	private Long userId;

	@Column(nullable = false, length = 10)
	private String bankCode;

	// AES-256-GCM으로 암호화
	@Column(nullable = false)
	private String accountNumberEnc;

	// 예금주명
	@Column(nullable = false, length = 50)
	private String accountHolder;

	// 계좌 인증에 성공한 시각
	@Column(nullable = false)
	private Instant verifiedAt;
}
