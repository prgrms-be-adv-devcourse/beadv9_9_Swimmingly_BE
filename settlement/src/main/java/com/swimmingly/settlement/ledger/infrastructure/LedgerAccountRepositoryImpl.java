package com.swimmingly.settlement.ledger.infrastructure;

import com.swimmingly.settlement.ledger.domain.AccountType;
import com.swimmingly.settlement.ledger.domain.LedgerAccount;
import com.swimmingly.settlement.ledger.domain.LedgerAccountRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class LedgerAccountRepositoryImpl implements LedgerAccountRepository {

	private final LedgerAccountJpaRepository ledgerAccountJpaRepository;

	@Override
	public Optional<LedgerAccount> findByAccountTypeAndOwnerId(AccountType accountType, Long ownerId) {
		return ledgerAccountJpaRepository.findByAccountTypeAndOwnerId(accountType, ownerId);
	}

	@Override
	public void saveIfAbsent(LedgerAccount account) {
		ledgerAccountJpaRepository.insertIfAbsent(account.getAccountType().name(), account.getOwnerId());
	}
}
