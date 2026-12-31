package com.swimmingly.settlement.ledger.infrastructure;

import com.swimmingly.settlement.ledger.domain.DepositBalance;
import com.swimmingly.settlement.ledger.domain.DepositBalanceRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class DepositBalanceRepositoryImpl implements DepositBalanceRepository {

	private final DepositBalanceJpaRepository depositBalanceJpaRepository;

	@Override
	public Optional<DepositBalance> findByUserIdForUpdate(Long userId) {
		return depositBalanceJpaRepository.findByUserIdForUpdate(userId);
	}

	@Override
	public void saveIfAbsent(DepositBalance depositBalance) {
		depositBalanceJpaRepository.insertIfAbsent(depositBalance.getUserId(), depositBalance.getLedgerAccountId(),
				depositBalance.getBalance());
	}
}
