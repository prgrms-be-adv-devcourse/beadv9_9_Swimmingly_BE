package com.swimmingly.settlement.ledger.domain;

import com.swimmingly.common.response.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum LedgerErrorStatus implements ErrorCode {

	INSUFFICIENT_BALANCE(HttpStatus.CONFLICT, "LEDGER-001", "예치금 잔액이 부족합니다."),
	IDEMPOTENCY_CONFLICT(HttpStatus.CONFLICT, "LEDGER-002", "같은 요청이 다른 내용으로 이미 처리되었습니다.");

	private final HttpStatus httpStatus;
	private final String code;
	private final String message;
}
