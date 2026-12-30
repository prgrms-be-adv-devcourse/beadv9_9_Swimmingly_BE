package com.swimmingly.settlement.ledger.domain;

/**
 * 원장 거래 종류. 값을 바꾸면 ledger_transaction의 CHECK 제약도 함께 바꿉니다.
 */
public enum LedgerTxType {

	CHARGE,
	CHARGE_CANCEL,
	CHARGE_CANCEL_REVERT,
	PAYMENT,
	PAYMENT_REVERT,
	REFUND,
	CONFIRM,
	PAYOUT,
	ADJUSTMENT
}
