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
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

/**
 * 원장 거래. 저장한 뒤에는 수정하지 않고, 틀리면 반대 거래를 추가합니다.
 */
@Entity
@Immutable
@Table(name = "ledger_transaction")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerTransaction {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false, length = 30)
	private LedgerTxType txType;

	@Column(nullable = false, updatable = false, unique = true, length = 100)
	private String idempotencyKey;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false, length = 30)
	private LedgerRefType refType;

	@Column(nullable = false, updatable = false)
	private Long refId;

	@Column(updatable = false)
	private Long paymentId;

	@Column(updatable = false, length = 30)
	private String orderNo;

	@Column(updatable = false)
	private String description;

	/** 거래가 실제로 일어난 시각. 기록한 시각은 createdAt입니다. */
	@Column(nullable = false, updatable = false)
	private Instant occurredAt;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Builder
	private LedgerTransaction(LedgerTxType txType, String idempotencyKey, LedgerRefType refType, Long refId,
			Long paymentId, String orderNo, String description, Instant occurredAt) {
		this.txType = txType;
		this.idempotencyKey = idempotencyKey;
		this.refType = refType;
		this.refId = refId;
		this.paymentId = paymentId;
		this.orderNo = orderNo;
		this.description = description;
		this.occurredAt = occurredAt;
	}

	/**
	 * 같은 멱등키로 다시 온 요청이 같은 거래인지 확인합니다. occurredAt, orderNo, description은 비교하지 않습니다.
	 */
	public boolean hasSameContent(LedgerTransaction other) {
		return txType == other.txType
				&& refType == other.refType
				&& Objects.equals(refId, other.refId)
				&& Objects.equals(paymentId, other.paymentId);
	}
}
