package com.swimmingly.settlement.ledger.domain;

import java.util.List;
import java.util.Optional;

public interface LedgerTransactionRepository {

	/**
	 * 거래를 저장합니다. 전달한 객체에는 ID가 채워지지 않으므로 반환값을 사용합니다.
	 *
	 * @return 새로 저장하면 거래 ID, 같은 멱등키의 거래가 이미 있으면 empty
	 */
	Optional<Long> saveIfAbsent(LedgerTransaction transaction);

	Optional<LedgerTransaction> findByIdempotencyKey(String idempotencyKey);

	List<LedgerEntry> findEntriesByTransactionId(Long transactionId);

	void saveEntries(List<LedgerEntry> entries);
}
