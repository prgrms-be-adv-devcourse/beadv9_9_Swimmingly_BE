package com.swimmingly.settlement.ledger.domain;

import java.util.Optional;

public interface LedgerAccountRepository {

	Optional<LedgerAccount> findByAccountTypeAndOwnerId(AccountType accountType, Long ownerId);

	/**
	 * 같은 계정이 이미 있으면 저장하지 않습니다. 전달한 객체에는 ID가 채워지지 않으므로 다시 조회해서 사용합니다.
	 */
	void saveIfAbsent(LedgerAccount account);
}
