package com.swimmingly.settlement.ledger.infrastructure;

import com.swimmingly.settlement.ledger.domain.LedgerEntry;
import com.swimmingly.settlement.ledger.domain.LedgerTransaction;
import com.swimmingly.settlement.ledger.domain.LedgerTransactionRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class LedgerTransactionRepositoryImpl implements LedgerTransactionRepository {

	private final LedgerTransactionJpaRepository ledgerTransactionJpaRepository;
	private final LedgerEntryJpaRepository ledgerEntryJpaRepository;

	@Override
	public Optional<Long> saveIfAbsent(LedgerTransaction transaction) {
		int inserted = ledgerTransactionJpaRepository.insertIfAbsent(transaction.getTxType().name(),
				transaction.getIdempotencyKey(), transaction.getRefType().name(), transaction.getRefId(),
				transaction.getPaymentId(), transaction.getOrderNo(), transaction.getDescription(),
				transaction.getOccurredAt());
		if (inserted == 0) {
			return Optional.empty();
		}
		Long transactionId = ledgerTransactionJpaRepository.findIdByIdempotencyKey(transaction.getIdempotencyKey())
				.orElseThrow(() -> new IllegalStateException("저장한 원장 거래를 찾을 수 없습니다."));
		return Optional.of(transactionId);
	}

	@Override
	public Optional<LedgerTransaction> findByIdempotencyKey(String idempotencyKey) {
		return ledgerTransactionJpaRepository.findByIdempotencyKey(idempotencyKey);
	}

	@Override
	public List<LedgerEntry> findEntriesByTransactionId(Long transactionId) {
		return ledgerEntryJpaRepository.findByTransactionId(transactionId);
	}

	@Override
	public void saveEntries(List<LedgerEntry> entries) {
		ledgerEntryJpaRepository.saveAll(entries);
	}
}
