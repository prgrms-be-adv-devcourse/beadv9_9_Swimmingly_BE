package com.swimmingly.settlement.ledger.application.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.swimmingly.settlement.ledger.application.dto.LedgerRecordCommand.LedgerRecordCommandBuilder;
import com.swimmingly.settlement.ledger.domain.AccountType;
import com.swimmingly.settlement.ledger.domain.LedgerLine;
import com.swimmingly.settlement.ledger.domain.LedgerLines;
import com.swimmingly.settlement.ledger.domain.LedgerRefType;
import com.swimmingly.settlement.ledger.domain.LedgerTxType;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class LedgerRecordCommandTest {

	@Test
	@DisplayName("규칙에 맞으면 만들 수 있고 paymentId, orderNo, description은 비워도 된다")
	void create() {
		LedgerRecordCommand command = validCommand().build();

		assertThat(command.lines().values()).hasSize(2);
		assertThat(command.paymentId()).isNull();
		assertThat(command.orderNo()).isNull();
		assertThat(command.description()).isNull();
	}

	@Test
	@DisplayName("필수값이 없으면 예외가 발생한다")
	void requiredFields() {
		assertInvalid(validCommand().txType(null), "거래 유형");
		assertInvalid(validCommand().refType(null), "참조 종류");
		assertInvalid(validCommand().refId(null), "참조 ID");
		assertInvalid(validCommand().occurredAt(null), "거래 시각");
		assertInvalid(validCommand().lines(null), "기록 줄");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"", " "})
	@DisplayName("멱등키가 비어 있으면 예외가 발생한다")
	void blankIdempotencyKey(String idempotencyKey) {
		assertInvalid(validCommand().idempotencyKey(idempotencyKey), "멱등키");
	}

	private static LedgerRecordCommandBuilder validCommand() {
		return LedgerRecordCommand.builder()
				.txType(LedgerTxType.CHARGE)
				.idempotencyKey("charge-1")
				.refType(LedgerRefType.PAYMENT)
				.refId(1L)
				.occurredAt(Instant.parse("2026-12-30T00:00:00Z"))
				.lines(new LedgerLines(List.of(
						new LedgerLine(AccountType.PG_PENDING, 0L, -1_000, null, null),
						new LedgerLine(AccountType.DEPOSIT, 1L, 1_000, null, null))));
	}

	private static void assertInvalid(LedgerRecordCommandBuilder builder, String message) {
		assertThatIllegalArgumentException().isThrownBy(builder::build).withMessageContaining(message);
	}
}
