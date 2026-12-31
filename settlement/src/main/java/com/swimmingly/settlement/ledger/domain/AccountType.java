package com.swimmingly.settlement.ledger.domain;

/**
 * 원장 계정 종류. 값을 바꾸면 ledger_account의 CHECK 제약도 함께 바꿉니다.
 */
public enum AccountType {

	DEPOSIT,
	ESCROW,
	PG_PENDING,
	SELLER_PAYABLE,
	PLATFORM_FEE,
	PAID_OUT;

	/**
	 * 소유자가 없는 시스템 계정이면 true. 시스템 계정은 마이그레이션에서 만듭니다.
	 */
	public boolean isSystemAccount() {
		return switch (this) {
			case ESCROW, PG_PENDING, PLATFORM_FEE -> true;
			case DEPOSIT, SELLER_PAYABLE, PAID_OUT -> false;
		};
	}
}
