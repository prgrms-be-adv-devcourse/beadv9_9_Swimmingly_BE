package com.swimmingly.settlement.ledger.domain;

/**
 * 원장 거래의 근거가 되는 대상. 값을 바꾸면 ledger_transaction의 CHECK 제약도 함께 바꿉니다.
 */
public enum LedgerRefType {

	PAYMENT,
	PAYMENT_ATTEMPT,
	REFUND,
	ORDER_ITEM,
	SHIPPING_GROUP,
	SETTLEMENT,
	RECON_MISMATCH
}
