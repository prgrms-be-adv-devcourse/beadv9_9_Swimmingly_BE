package com.swimmingly.settlement.ledger.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

/**
 * 원장 계정. ESCROW, PG_PENDING, PLATFORM_FEE는 소유자가 없어 ownerId가 0입니다.
 */
@Entity
@Table(name = "ledger_account")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerAccount {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false, length = 30)
	private AccountType accountType;

	@Column(nullable = false, updatable = false)
	private Long ownerId;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	private LedgerAccount(AccountType accountType, Long ownerId) {
		this.accountType = accountType;
		this.ownerId = ownerId;
	}

	public static LedgerAccount create(AccountType accountType, Long ownerId) {
		return new LedgerAccount(accountType, ownerId);
	}
}
