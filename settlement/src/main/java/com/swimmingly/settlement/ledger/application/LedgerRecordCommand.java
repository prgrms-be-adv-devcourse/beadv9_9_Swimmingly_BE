package com.swimmingly.settlement.ledger.application;

import com.swimmingly.settlement.ledger.domain.AccountType;
import com.swimmingly.settlement.ledger.domain.LedgerRefType;
import com.swimmingly.settlement.ledger.domain.LedgerTxType;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import lombok.Builder;

/**
 * 원장에 기록할 거래 하나. 규칙에 맞지 않으면 만들 수 없습니다.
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
		List<Line> lines
) {

	/** 소유자가 없는 시스템 계정의 ownerId */
	static final long SYSTEM_OWNER_ID = 0L;

	public LedgerRecordCommand {
		require(txType != null, "거래 유형은 필수입니다.");
		require(idempotencyKey != null && !idempotencyKey.isBlank(), "멱등키는 필수입니다.");
		require(refType != null, "참조 종류는 필수입니다.");
		require(refId != null, "참조 ID는 필수입니다.");
		require(occurredAt != null, "거래 시각은 필수입니다.");
		require(lines != null && lines.stream().noneMatch(Objects::isNull), "기록 줄은 필수입니다.");
		lines = List.copyOf(lines);
		require(lines.size() >= 2, "기록은 2줄 이상이어야 합니다.");
		require(lines.stream().filter(line -> line.accountType() == AccountType.DEPOSIT).count() <= 1,
				"DEPOSIT 줄은 최대 1개입니다.");
		require(sum(lines) == 0, "금액 합계는 0원이어야 합니다.");
	}

	private static long sum(List<Line> lines) {
		try {
			return lines.stream().mapToLong(Line::amount).reduce(0L, Math::addExact);
		} catch (ArithmeticException e) {
			throw new IllegalArgumentException("금액 합계가 허용 범위를 넘었습니다.", e);
		}
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new IllegalArgumentException(message);
		}
	}

	/**
	 * 계정 하나의 증감. 금액이 양수면 증가, 음수면 감소입니다.
	 */
	@Builder
	public record Line(
			AccountType accountType,
			Long ownerId,
			long amount,
			Long orderItemId,
			Long shippingGroupId
	) {

		public Line {
			require(accountType != null, "계정 유형은 필수입니다.");
			require(ownerId != null, "ownerId는 필수입니다.");
			require(amount != 0, "0원은 기록할 수 없습니다.");
			if (isSystemAccount(accountType)) {
				require(ownerId == SYSTEM_OWNER_ID, accountType + "의 ownerId는 0이어야 합니다.");
			} else {
				require(ownerId > 0, accountType + "의 ownerId는 1 이상이어야 합니다.");
			}
			if (accountType == AccountType.ESCROW) {
				require((orderItemId == null) != (shippingGroupId == null),
						"ESCROW 줄에는 orderItemId와 shippingGroupId 중 하나만 있어야 합니다.");
			} else {
				require(orderItemId == null && shippingGroupId == null,
						"orderItemId와 shippingGroupId는 ESCROW 줄에만 쓸 수 있습니다.");
			}
		}

		private static boolean isSystemAccount(AccountType accountType) {
			return switch (accountType) {
				case ESCROW, PG_PENDING, PLATFORM_FEE -> true;
				case DEPOSIT, SELLER_PAYABLE, PAID_OUT -> false;
			};
		}
	}
}
