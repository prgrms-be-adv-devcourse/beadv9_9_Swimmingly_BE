package com.swimmingly.settlement.ledger.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LedgerLinesTest {

	@Test
	@DisplayName("전달한 목록을 나중에 바꿔도 기록 줄은 그대로다")
	void linesAreImmutable() {
		List<LedgerLine> values = new ArrayList<>(List.of(pgPending(-1_000), deposit(1L, 1_000)));
		LedgerLines lines = new LedgerLines(values);

		values.clear();

		assertThat(lines.values()).hasSize(2).isUnmodifiable();
	}

	@Test
	@DisplayName("목록이 없거나 빈 줄이 있으면 예외가 발생한다")
	void nullLines() {
		assertInvalid(null, "기록 줄");
		assertInvalid(Arrays.asList(pgPending(-1_000), null), "기록 줄");
	}

	@Test
	@DisplayName("기록이 2줄보다 적으면 예외가 발생한다")
	void lessThanTwoLines() {
		assertInvalid(List.of(), "2줄 이상");
		assertInvalid(List.of(pgPending(1_000)), "2줄 이상");
	}

	@Test
	@DisplayName("금액 합계가 1원이라도 어긋나면 예외가 발생한다")
	void sumIsNotZero() {
		assertInvalid(List.of(pgPending(-1_000), deposit(1L, 1_001)), "합계는 0원");
	}

	@Test
	@DisplayName("금액 합계가 long 범위를 넘으면 예외가 발생한다")
	void sumOverflow() {
		// 범위를 넘은 값이 되돌아와 0원처럼 보이는 조합
		assertInvalid(List.of(pgPending(Long.MIN_VALUE), pgPending(Long.MIN_VALUE)), "범위");
	}

	@Test
	@DisplayName("DEPOSIT 줄이 2개면 예외가 발생한다")
	void twoDepositLines() {
		assertInvalid(List.of(deposit(1L, -1_000), deposit(2L, 1_000)), "DEPOSIT 줄");
	}

	private static LedgerLine pgPending(long amount) {
		return new LedgerLine(AccountType.PG_PENDING, 0L, amount, null, null);
	}

	private static LedgerLine deposit(Long userId, long amount) {
		return new LedgerLine(AccountType.DEPOSIT, userId, amount, null, null);
	}

	private static void assertInvalid(List<LedgerLine> values, String message) {
		assertThatIllegalArgumentException().isThrownBy(() -> new LedgerLines(values)).withMessageContaining(message);
	}
}
