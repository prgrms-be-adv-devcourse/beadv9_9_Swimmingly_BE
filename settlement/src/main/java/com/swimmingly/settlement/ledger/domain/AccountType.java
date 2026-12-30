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
	PAID_OUT
}
