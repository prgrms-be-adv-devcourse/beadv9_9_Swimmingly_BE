package com.swimmingly.settlement.ledger.infrastructure;

import com.swimmingly.settlement.ledger.domain.AccountType;
import com.swimmingly.settlement.ledger.domain.LedgerAccount;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface LedgerAccountJpaRepository extends JpaRepository<LedgerAccount, Long> {

	Optional<LedgerAccount> findByAccountTypeAndOwnerId(AccountType accountType, Long ownerId);

	/**
	 * 같은 계정이 이미 있으면 저장하지 않고 0을 반환합니다.
	 */
	@Modifying
	@Query(value = """
			INSERT INTO ledger_account (account_type, owner_id)
			VALUES (:accountType, :ownerId)
			ON CONFLICT (account_type, owner_id) DO NOTHING
			""", nativeQuery = true)
	int insertIfAbsent(@Param("accountType") String accountType, @Param("ownerId") Long ownerId);
}
