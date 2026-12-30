package com.swimmingly.settlement.ledger.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

/**
 * 거래에 속한 계정별 증감 기록. 추가만 하며 수정하지 않습니다.
 */
@Entity
@Immutable
@Table(name = "ledger_entry")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerEntry {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, updatable = false)
	private Long transactionId;

	@Column(nullable = false, updatable = false)
	private Long accountId;

	/** shippingGroupId와 함께 채울 수 없습니다. */
	@Column(updatable = false)
	private Long orderItemId;

	@Column(updatable = false)
	private Long shippingGroupId;

	@Column(nullable = false, updatable = false)
	private Long amount;

	@Column(updatable = false)
	private Long balanceAfter;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Builder
	private LedgerEntry(Long transactionId, Long accountId, Long orderItemId, Long shippingGroupId, Long amount,
			Long balanceAfter) {
		this.transactionId = transactionId;
		this.accountId = accountId;
		this.orderItemId = orderItemId;
		this.shippingGroupId = shippingGroupId;
		this.amount = amount;
		this.balanceAfter = balanceAfter;
	}
}
