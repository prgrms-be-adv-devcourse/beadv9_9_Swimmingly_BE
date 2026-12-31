package com.swimmingly.settlement.ledger.infrastructure;

import com.swimmingly.settlement.ledger.domain.LedgerTransaction;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface LedgerTransactionJpaRepository extends JpaRepository<LedgerTransaction, Long> {

	/**
	 * 같은 멱등키의 거래가 이미 있으면 저장하지 않고 0을 반환합니다.
	 */
	@Modifying
	@Query(value = """
			INSERT INTO ledger_transaction
				(tx_type, idempotency_key, ref_type, ref_id, payment_id, order_no, description, occurred_at)
			VALUES
				(:txType, :idempotencyKey, :refType, :refId, :paymentId, :orderNo, :description, :occurredAt)
			ON CONFLICT (idempotency_key) DO NOTHING
			""", nativeQuery = true)
	int insertIfAbsent(@Param("txType") String txType, @Param("idempotencyKey") String idempotencyKey,
			@Param("refType") String refType, @Param("refId") Long refId, @Param("paymentId") Long paymentId,
			@Param("orderNo") String orderNo, @Param("description") String description,
			@Param("occurredAt") Instant occurredAt);

	@Query("SELECT t.id FROM LedgerTransaction t WHERE t.idempotencyKey = :idempotencyKey")
	Optional<Long> findIdByIdempotencyKey(@Param("idempotencyKey") String idempotencyKey);

	Optional<LedgerTransaction> findByIdempotencyKey(String idempotencyKey);
}
