package com.swimmingly.settlement.ledger.domain;

import java.util.List;
import java.util.Objects;

/**
 * 거래 하나에 속한 기록 줄 전체. 합계가 0원이 아니면 만들 수 없습니다.
 */
public record LedgerLines(List<LedgerLine> values) {

	public LedgerLines {
		require(values != null && values.stream().noneMatch(Objects::isNull), "기록 줄은 필수입니다.");
		values = List.copyOf(values);
		require(values.size() >= 2, "기록은 2줄 이상이어야 합니다.");
		require(values.stream().filter(line -> line.accountType() == AccountType.DEPOSIT).count() <= 1,
				"DEPOSIT 줄은 최대 1개입니다.");
		require(sum(values) == 0, "금액 합계는 0원이어야 합니다.");
	}

	private static long sum(List<LedgerLine> lines) {
		try {
			return lines.stream().mapToLong(LedgerLine::amount).reduce(0L, Math::addExact);
		} catch (ArithmeticException e) {
			throw new IllegalArgumentException("금액 합계가 허용 범위를 넘었습니다.", e);
		}
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new IllegalArgumentException(message);
		}
	}
}
