package com.swimmingly.settlement.ledger.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.swimmingly.settlement.ledger.application.LedgerRecordCommand.Line;
import com.swimmingly.settlement.ledger.application.LedgerRecordCommand.LedgerRecordCommandBuilder;
import com.swimmingly.settlement.ledger.domain.AccountType;
import com.swimmingly.settlement.ledger.domain.LedgerRefType;
import com.swimmingly.settlement.ledger.domain.LedgerTxType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class LedgerRecordCommandTest {

	@Test
	@DisplayName("규칙에 맞으면 만들 수 있고 paymentId, orderNo, description은 비워도 된다")
	void create() {
		LedgerRecordCommand command = validCommand().build();

		assertThat(command.lines()).hasSize(2);
		assertThat(command.paymentId()).isNull();
		assertThat(command.orderNo()).isNull();
		assertThat(command.description()).isNull();
	}

	@Test
	@DisplayName("전달한 목록을 나중에 바꿔도 기록 줄은 그대로다")
	void linesAreImmutable() {
		List<Line> lines = new ArrayList<>(chargeLines(1_000));
		LedgerRecordCommand command = validCommand().lines(lines).build();

		lines.clear();

		assertThat(command.lines()).hasSize(2).isUnmodifiable();
	}

	@Test
	@DisplayName("필수값이 없으면 예외가 발생한다")
	void requiredFields() {
		assertInvalid(validCommand().txType(null), "거래 유형");
		assertInvalid(validCommand().refType(null), "참조 종류");
		assertInvalid(validCommand().refId(null), "참조 ID");
		assertInvalid(validCommand().occurredAt(null), "거래 시각");
		assertInvalid(validCommand().lines(null), "기록 줄");
		assertInvalid(validCommand().lines(Arrays.asList(pgPending(-1_000), null)), "기록 줄");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"", " "})
	@DisplayName("멱등키가 비어 있으면 예외가 발생한다")
	void blankIdempotencyKey(String idempotencyKey) {
		assertInvalid(validCommand().idempotencyKey(idempotencyKey), "멱등키");
	}

	@Test
	@DisplayName("기록이 2줄보다 적으면 예외가 발생한다")
	void lessThanTwoLines() {
		assertInvalid(validCommand().lines(List.of()), "2줄 이상");
		assertInvalid(validCommand().lines(List.of(pgPending(1_000))), "2줄 이상");
	}

	@Test
	@DisplayName("금액 합계가 1원이라도 어긋나면 예외가 발생한다")
	void sumIsNotZero() {
		assertInvalid(validCommand().lines(List.of(pgPending(-1_000), deposit(1L, 1_001))), "합계는 0원");
	}

	@Test
	@DisplayName("금액 합계가 long 범위를 넘으면 예외가 발생한다")
	void sumOverflow() {
		// 범위를 넘은 값이 되돌아와 0원처럼 보이는 조합
		assertInvalid(validCommand().lines(List.of(pgPending(Long.MIN_VALUE), pgPending(Long.MIN_VALUE))), "범위");
	}

	@Test
	@DisplayName("DEPOSIT 줄이 2개면 예외가 발생한다")
	void twoDepositLines() {
		assertInvalid(validCommand().lines(List.of(deposit(1L, -1_000), deposit(2L, 1_000))), "DEPOSIT 줄");
	}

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
		Line line = new Line(AccountType.ESCROW, 0L, 1_000, orderItemId, shippingGroupId);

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

	private static LedgerRecordCommandBuilder validCommand() {
		return LedgerRecordCommand.builder()
				.txType(LedgerTxType.CHARGE)
				.idempotencyKey("charge-1")
				.refType(LedgerRefType.PAYMENT)
				.refId(1L)
				.occurredAt(Instant.parse("2026-12-30T00:00:00Z"))
				.lines(chargeLines(1_000));
	}

	private static List<Line> chargeLines(long amount) {
		return List.of(pgPending(-amount), deposit(1L, amount));
	}

	private static Line pgPending(long amount) {
		return new Line(AccountType.PG_PENDING, 0L, amount, null, null);
	}

	private static Line deposit(Long userId, long amount) {
		return new Line(AccountType.DEPOSIT, userId, amount, null, null);
	}

	private static void assertInvalid(LedgerRecordCommandBuilder builder, String message) {
		assertThatIllegalArgumentException().isThrownBy(builder::build).withMessageContaining(message);
	}

	private static void assertInvalidLine(AccountType accountType, Long ownerId, long amount, Long orderItemId,
			Long shippingGroupId, String message) {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new Line(accountType, ownerId, amount, orderItemId, shippingGroupId))
				.withMessageContaining(message);
	}
}
