package com.swimmingly.settlement.ledger.domain;

import com.swimmingly.common.exception.GeneralException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * 회원의 현재 예치금 잔액. 회원마다 한 줄이며 회원 ID를 기본 키로 씁니다.
 */
@Entity
@Table(name = "deposit_balance")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DepositBalance {

	@Id
	private Long userId;

	@Column(nullable = false, updatable = false, unique = true)
	private Long ledgerAccountId;

	@Column(nullable = false)
	private long balance;

	@UpdateTimestamp
	@Column(nullable = false)
	private Instant updatedAt;

	private DepositBalance(Long userId, Long ledgerAccountId) {
		this.userId = userId;
		this.ledgerAccountId = ledgerAccountId;
		this.balance = 0;
	}

	public static DepositBalance create(Long userId, Long ledgerAccountId) {
		return new DepositBalance(userId, ledgerAccountId);
	}

	public void deposit(long amount) {
		validatePositive(amount);
		this.balance = Math.addExact(this.balance, amount);
	}

	public void withdraw(long amount) {
		validatePositive(amount);
		if (amount > this.balance) {
			throw new GeneralException(LedgerErrorStatus.INSUFFICIENT_BALANCE);
		}
		this.balance -= amount;
	}

	private static void validatePositive(long amount) {
		if (amount <= 0) {
			throw new IllegalArgumentException("금액은 0보다 커야 합니다. amount=" + amount);
		}
	}
}
