package com.swimmingly.settlement.ledger.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class LedgerLineTest {

	@Test
	@DisplayName("0원인 줄은 만들 수 없다")
	void zeroAmount() {
		assertInvalidLine(AccountType.PG_PENDING, 0L, 0, null, null, "0원");
	}

	@Test
	@DisplayName("줄에 계정 유형이나 ownerId가 없으면 예외가 발생한다")
	void requiredLineFields() {
		assertInvalidLine(null, 0L, 1_000, null, null, "계정 유형");
		assertInvalidLine(AccountType.DEPOSIT, null, 1_000, null, null, "ownerId");
	}

	@ParameterizedTest
	@CsvSource({"10,", ",20"})
	@DisplayName("ESCROW 줄은 orderItemId와 shippingGroupId 중 하나만 있으면 만들 수 있다")
	void escrowWithSingleTarget(Long orderItemId, Long shippingGroupId) {
		LedgerLine line = new LedgerLine(AccountType.ESCROW, 0L, 1_000, orderItemId, shippingGroupId);

		assertThat(line.orderItemId()).isEqualTo(orderItemId);
		assertThat(line.shippingGroupId()).isEqualTo(shippingGroupId);
	}

	@ParameterizedTest
	@CsvSource({",", "10,20"})
	@DisplayName("ESCROW 줄에 orderItemId와 shippingGroupId가 둘 다 없거나 둘 다 있으면 예외가 발생한다")
	void escrowWithoutSingleTarget(Long orderItemId, Long shippingGroupId) {
		assertInvalidLine(AccountType.ESCROW, 0L, 1_000, orderItemId, shippingGroupId, "중 하나만");
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, mode = EnumSource.Mode.EXCLUDE, names = "ESCROW")
	@DisplayName("ESCROW가 아닌 줄에 orderItemId나 shippingGroupId가 있으면 예외가 발생한다")
	void targetOnOtherAccount(AccountType accountType) {
		Long ownerId = accountType == AccountType.PG_PENDING || accountType == AccountType.PLATFORM_FEE ? 0L : 1L;

		assertInvalidLine(accountType, ownerId, 1_000, 10L, null, "ESCROW 줄에만");
		assertInvalidLine(accountType, ownerId, 1_000, null, 20L, "ESCROW 줄에만");
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"ESCROW", "PG_PENDING", "PLATFORM_FEE"})
	@DisplayName("시스템 계정의 ownerId가 0이 아니면 예외가 발생한다")
	void systemAccountWithOwner(AccountType accountType) {
		Long orderItemId = accountType == AccountType.ESCROW ? 10L : null;

		assertInvalidLine(accountType, 1L, 1_000, orderItemId, null, "ownerId는 0");
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"DEPOSIT", "SELLER_PAYABLE", "PAID_OUT"})
	@DisplayName("회원·스토어 계정의 ownerId가 1보다 작으면 예외가 발생한다")
	void ownedAccountWithoutOwner(AccountType accountType) {
		assertInvalidLine(accountType, 0L, 1_000, null, null, "1 이상");
		assertInvalidLine(accountType, -1L, 1_000, null, null, "1 이상");
	}

	private static void assertInvalidLine(AccountType accountType, Long ownerId, long amount, Long orderItemId,
			Long shippingGroupId, String message) {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new LedgerLine(accountType, ownerId, amount, orderItemId, shippingGroupId))
				.withMessageContaining(message);
	}
}
