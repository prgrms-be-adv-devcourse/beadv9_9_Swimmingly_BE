package com.swimmingly.settlement.ledger.application.dto;

import com.swimmingly.settlement.ledger.domain.LedgerLines;
import com.swimmingly.settlement.ledger.domain.LedgerRefType;
import com.swimmingly.settlement.ledger.domain.LedgerTxType;
import java.time.Instant;
import lombok.Builder;

/**
 * 원장에 기록할 거래 하나. 필수값이 없으면 만들 수 없습니다.
 */
@Builder
public record LedgerRecordCommand(
		LedgerTxType txType,
		String idempotencyKey,
		LedgerRefType refType,
		Long refId,
		Long paymentId,
		String orderNo,
		String description,
		Instant occurredAt,
		LedgerLines lines
) {

	public LedgerRecordCommand {
		require(txType != null, "거래 유형은 필수입니다.");
		require(idempotencyKey != null && !idempotencyKey.isBlank(), "멱등키는 필수입니다.");
		require(refType != null, "참조 종류는 필수입니다.");
		require(refId != null, "참조 ID는 필수입니다.");
		require(occurredAt != null, "거래 시각은 필수입니다.");
		require(lines != null, "기록 줄은 필수입니다.");
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new IllegalArgumentException(message);
		}
	}
}
