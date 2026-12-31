package com.swimmingly.settlement.ledger.infrastructure;

import com.swimmingly.settlement.ledger.domain.DepositBalance;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface DepositBalanceJpaRepository extends JpaRepository<DepositBalance, Long> {

	/**
	 * 잔액을 바꿀 때 사용합니다. 잠그기 전에 findById 등으로 먼저 조회하면 오래된 잔액이 남을 수 있습니다.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT b FROM DepositBalance b WHERE b.userId = :userId")
	Optional<DepositBalance> findByUserIdForUpdate(@Param("userId") Long userId);

	/**
	 * 회원의 잔액이 이미 있으면 저장하지 않고 0을 반환합니다.
	 */
	@Modifying
	@Query(value = """
			INSERT INTO deposit_balance (user_id, ledger_account_id, balance)
			VALUES (:userId, :ledgerAccountId, :balance)
			ON CONFLICT (user_id) DO NOTHING
			""", nativeQuery = true)
	int insertIfAbsent(@Param("userId") Long userId, @Param("ledgerAccountId") Long ledgerAccountId,
			@Param("balance") long balance);
}
