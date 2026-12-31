package com.swimmingly.settlement.ledger.domain;

import java.util.Optional;

public interface DepositBalanceRepository {

	/**
	 * 잔액을 잠그고 조회합니다. 잔액을 바꿀 때 사용합니다.
	 * 잠그기 전에 잠금 없이 먼저 조회하면 오래된 잔액이 남을 수 있습니다.
	 */
	Optional<DepositBalance> findByUserIdForUpdate(Long userId);

	/**
	 * 회원의 잔액이 이미 있으면 저장하지 않습니다. 잔액을 바꾸려면 저장한 뒤 findByUserIdForUpdate로 다시 조회합니다.
	 */
	void saveIfAbsent(DepositBalance depositBalance);
}
