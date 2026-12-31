package com.swimmingly.settlement.ledger.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LedgerTransactionTest {

	@Test
	@DisplayName("거래 시각, 주문번호, 설명만 다르면 같은 내용이다")
	void sameContent() {
		LedgerTransaction other = builder()
				.occurredAt(Instant.parse("2026-12-02T00:00:00Z"))
				.orderNo("ORDER-2")
				.description(null)
				.build();

		assertThat(builder().build().hasSameContent(other)).isTrue();
		assertThat(builder().paymentId(null).build().hasSameContent(builder().paymentId(null).build())).isTrue();
	}

	@Test
	@DisplayName("거래 유형, 참조 종류, 참조 ID, 결제 ID 중 하나라도 다르면 다른 내용이다")
	void differentContent() {
		LedgerTransaction transaction = builder().build();

		assertThat(transaction.hasSameContent(builder().txType(LedgerTxType.REFUND).build())).isFalse();
		assertThat(transaction.hasSameContent(builder().refType(LedgerRefType.REFUND).build())).isFalse();
		assertThat(transaction.hasSameContent(builder().refId(1_001L).build())).isFalse();
		assertThat(transaction.hasSameContent(builder().paymentId(2_001L).build())).isFalse();
		assertThat(transaction.hasSameContent(builder().paymentId(null).build())).isFalse();
		assertThat(builder().paymentId(null).build().hasSameContent(transaction)).isFalse();
	}

	// Long 캐시 범위(-128~127) 밖의 ID를 써서 값으로 비교하는지 확인합니다.
	private static LedgerTransaction.LedgerTransactionBuilder builder() {
		return LedgerTransaction.builder()
				.txType(LedgerTxType.PAYMENT)
				.idempotencyKey("key")
				.refType(LedgerRefType.PAYMENT_ATTEMPT)
				.refId(1_000L)
				.paymentId(2_000L)
				.orderNo("ORDER-1")
				.description("예치금 결제")
				.occurredAt(Instant.parse("2026-12-01T00:00:00Z"));
	}
}
