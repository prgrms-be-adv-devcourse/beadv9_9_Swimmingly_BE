package com.swimmingly.settlement.ledger.application.dto;

/**
 * 원장 기록 결과.
 *
 * @param transactionId 새로 기록한 거래 ID. 같은 멱등키와 같은 내용으로 이미 기록했으면 기존 거래 ID
 * @param recorded 새로 기록하면 true, 같은 내용으로 이미 기록했으면 false
 */
public record LedgerRecordResult(Long transactionId, boolean recorded) {
}
