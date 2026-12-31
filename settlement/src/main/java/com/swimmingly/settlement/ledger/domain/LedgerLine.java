package com.swimmingly.settlement.ledger.domain;

import lombok.Builder;

/**
 * 계정 하나의 증감. 금액이 양수면 증가, 음수면 감소입니다. 규칙에 맞지 않으면 만들 수 없습니다.
 */
@Builder
public record LedgerLine(
		AccountType accountType,
		Long ownerId,
		long amount,
		Long orderItemId,
		Long shippingGroupId
) {

	/** 소유자가 없는 시스템 계정의 ownerId */
	private static final long SYSTEM_OWNER_ID = 0L;

	public LedgerLine {
		require(accountType != null, "계정 유형은 필수입니다.");
		require(ownerId != null, "ownerId는 필수입니다.");
		require(amount != 0, "0원은 기록할 수 없습니다.");
		if (accountType.isSystemAccount()) {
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

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new IllegalArgumentException(message);
		}
	}
}
