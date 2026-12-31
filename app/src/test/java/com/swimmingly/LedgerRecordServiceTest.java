package com.swimmingly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

import com.swimmingly.common.exception.GeneralException;
import com.swimmingly.settlement.ledger.application.LedgerRecordService;
import com.swimmingly.settlement.ledger.application.dto.LedgerRecordCommand;
import com.swimmingly.settlement.ledger.application.dto.LedgerRecordResult;
import com.swimmingly.settlement.ledger.domain.AccountType;
import com.swimmingly.settlement.ledger.domain.LedgerErrorStatus;
import com.swimmingly.settlement.ledger.domain.LedgerLine;
import com.swimmingly.settlement.ledger.domain.LedgerLines;
import com.swimmingly.settlement.ledger.domain.LedgerRefType;
import com.swimmingly.settlement.ledger.domain.LedgerTxType;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 커밋과 롤백 결과를 확인하려고 테스트에 @Transactional을 붙이지 않습니다. 대신 테스트마다 다른 회원과 멱등키를 씁니다.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class LedgerRecordServiceTest {

	private static final AtomicLong USER_ID_SEQUENCE = new AtomicLong(1_000);
	private static final AtomicLong ATTEMPT_ID_SEQUENCE = new AtomicLong(1_000);
	private static final Long PAYMENT_ID = 2L;

	@Autowired
	private LedgerRecordService ledgerRecordService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private DataSource dataSource;

	@Autowired
	private TransactionTemplate transactionTemplate;

	private Long userId;

	@BeforeEach
	void setUp() {
		userId = USER_ID_SEQUENCE.incrementAndGet();
	}

	@Test
	@DisplayName("PostgreSQL에서 테스트한다")
	void usesPostgreSql() throws SQLException {
		try (Connection connection = dataSource.getConnection()) {
			assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
		}
	}

	@Test
	@DisplayName("첫 충전이면 계정과 잔액을 만들고 기록한다")
	void firstCharge() {
		String key = newKey();

		LedgerRecordResult result = ledgerRecordService.record(charge(key, 10_000));

		assertThat(result.recorded()).isTrue();
		assertThat(result.transactionId()).isEqualTo(findTransactionId(key));
		assertThat(balance()).isEqualTo(10_000);
		assertThat(findEntries(key))
				.extracting(Entry::accountType, Entry::ownerId, Entry::amount, Entry::balanceAfter)
				.containsExactlyInAnyOrder(
						tuple("PG_PENDING", 0L, -10_000L, null),
						tuple("DEPOSIT", userId, 10_000L, 10_000L));
		assertSumIsZero(key);
	}

	@Test
	@DisplayName("추가로 충전하면 기존 잔액에 더한다")
	void additionalCharge() {
		ledgerRecordService.record(charge(newKey(), 10_000));
		String key = newKey();

		LedgerRecordResult result = ledgerRecordService.record(charge(key, 5_000));

		assertThat(result.recorded()).isTrue();
		assertThat(balance()).isEqualTo(15_000);
		assertThat(findEntries(key))
				.extracting(Entry::accountType, Entry::ownerId, Entry::amount, Entry::balanceAfter)
				.containsExactlyInAnyOrder(
						tuple("PG_PENDING", 0L, -5_000L, null),
						tuple("DEPOSIT", userId, 5_000L, 15_000L));
		assertSumIsZero(key);
	}

	@Test
	@DisplayName("예치금으로 결제하면 잔액을 줄이고 상품 금액과 배송비를 나눠 보관한다")
	void payWithDeposit() {
		ledgerRecordService.record(charge(newKey(), 10_000));
		Long attemptId = newAttemptId();
		String key = paymentKey(attemptId);

		LedgerRecordResult result = ledgerRecordService.record(payment(attemptId, 4_000, 3_000));

		assertThat(result.recorded()).isTrue();
		assertThat(balance()).isEqualTo(3_000);
		assertThat(findEntries(key))
				.extracting(Entry::accountType, Entry::ownerId, Entry::amount, Entry::balanceAfter,
						Entry::orderItemId, Entry::shippingGroupId)
				.containsExactlyInAnyOrder(
						tuple("DEPOSIT", userId, -7_000L, 3_000L, null, null),
						tuple("ESCROW", 0L, 4_000L, null, 10L, null),
						tuple("ESCROW", 0L, 3_000L, null, null, 20L));
		assertSumIsZero(key);
	}

	@Test
	@DisplayName("같은 멱등키로 다시 요청하면 false를 반환하고 기록과 잔액은 그대로다")
	void duplicateIdempotencyKey() {
		String key = newKey();
		LedgerRecordResult first = ledgerRecordService.record(charge(key, 10_000));
		List<Entry> entries = findEntries(key);

		LedgerRecordResult result = ledgerRecordService.record(charge(key, 10_000));

		assertThat(result).isEqualTo(new LedgerRecordResult(first.transactionId(), false));
		assertThat(balance()).isEqualTo(10_000);
		assertThat(countTransactions(key)).isEqualTo(1);
		assertThat(findEntries(key)).isEqualTo(entries).hasSize(2);
	}

	@Test
	@DisplayName("같은 멱등키로 금액이 다르면 LEDGER-002이고 기존 기록은 그대로다")
	void conflictByAmount() {
		String key = newKey();
		ledgerRecordService.record(charge(key, 10_000));

		assertIdempotencyConflict(charge(key, 5_000));
	}

	@Test
	@DisplayName("같은 멱등키로 회원이 다르면 LEDGER-002이고 새 회원의 계정과 잔액을 만들지 않는다")
	void conflictByUser() {
		String key = newKey();
		ledgerRecordService.record(charge(key, 10_000));
		Long otherUserId = USER_ID_SEQUENCE.incrementAndGet();

		assertIdempotencyConflict(command(key, 1L, List.of(
				new LedgerLine(AccountType.PG_PENDING, 0L, -10_000, null, null),
				new LedgerLine(AccountType.DEPOSIT, otherUserId, 10_000, null, null))));

		assertThat(countAccounts("DEPOSIT", otherUserId)).isZero();
		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM deposit_balance WHERE user_id = ?",
				Long.class, otherUserId)).isZero();
	}

	@Test
	@DisplayName("같은 멱등키로 합계는 같고 상품별 내역이 다르면 LEDGER-002이고 기존 기록은 그대로다")
	void conflictByOrderItems() {
		ledgerRecordService.record(charge(newKey(), 10_000));
		String key = newKey();
		ledgerRecordService.record(command(key, 1L, List.of(deposit(-7_000), item(10L, 4_000), item(11L, 3_000))));

		assertIdempotencyConflict(
				command(key, 1L, List.of(deposit(-7_000), item(10L, 3_000), item(11L, 4_000))));
	}

	@Test
	@DisplayName("같은 멱등키로 refId가 다르면 LEDGER-002이고 기존 기록은 그대로다")
	void conflictByRefId() {
		String key = newKey();
		List<LedgerLine> lines = List.of(
				new LedgerLine(AccountType.PG_PENDING, 0L, -10_000, null, null), deposit(10_000));
		ledgerRecordService.record(command(key, 1L, lines));

		assertIdempotencyConflict(command(key, 2L, lines));
	}

	@Test
	@DisplayName("같은 멱등키로 같은 줄의 개수만 다르면 LEDGER-002이고 기존 기록은 그대로다")
	void conflictByLineCount() {
		ledgerRecordService.record(charge(newKey(), 10_000));
		String key = newKey();
		ledgerRecordService.record(command(key, 1L,
				List.of(deposit(-3_000), item(10L, 1_000), item(10L, 1_000), item(11L, 1_000))));

		assertIdempotencyConflict(command(key, 1L,
				List.of(deposit(-3_000), item(10L, 1_000), item(11L, 1_000), item(11L, 1_000))));
	}

	@Test
	@DisplayName("같은 멱등키로 줄 순서, occurredAt, orderNo, description만 다르면 기존 거래 ID와 false를 반환한다")
	void sameContent() {
		ledgerRecordService.record(charge(newKey(), 10_000));
		String key = newKey();
		LedgerLine deposit = deposit(-6_000);
		LedgerLine firstItem = item(10L, 1_000);
		LedgerLine secondItem = item(11L, 4_000);
		LedgerRecordCommand.LedgerRecordCommandBuilder builder = LedgerRecordCommand.builder()
				.txType(LedgerTxType.PAYMENT)
				.idempotencyKey(key)
				.refType(LedgerRefType.PAYMENT_ATTEMPT)
				.refId(1L)
				.paymentId(PAYMENT_ID);
		LedgerRecordResult first = ledgerRecordService.record(builder
				.orderNo("ORDER-1")
				.description("예치금 결제")
				.occurredAt(Instant.parse("2026-12-01T00:00:00Z"))
				.lines(new LedgerLines(List.of(deposit, firstItem, firstItem, secondItem)))
				.build());
		Snapshot before = snapshot(key);

		LedgerRecordResult result = ledgerRecordService.record(builder
				.orderNo("ORDER-2")
				.description(null)
				.occurredAt(Instant.parse("2026-12-02T00:00:00Z"))
				.lines(new LedgerLines(List.of(secondItem, firstItem, deposit, firstItem)))
				.build());

		assertThat(result).isEqualTo(new LedgerRecordResult(first.transactionId(), false));
		assertThat(snapshot(key)).isEqualTo(before);
	}

	@Test
	@DisplayName("잔액이 부족하면 아무것도 남지 않고, 충전한 뒤 같은 멱등키로 다시 결제할 수 있다")
	void insufficientBalance() {
		ledgerRecordService.record(charge(newKey(), 6_999));
		Long attemptId = newAttemptId();
		String key = paymentKey(attemptId);

		assertInsufficientBalance(payment(attemptId, 4_000, 3_000));
		assertThat(balance()).isEqualTo(6_999);
		assertThat(countTransactions(key)).isZero();
		assertThat(countUserEntries()).isEqualTo(1);

		ledgerRecordService.record(charge(newKey(), 1));

		assertThat(ledgerRecordService.record(payment(attemptId, 4_000, 3_000)).recorded()).isTrue();
		assertThat(balance()).isZero();
		assertThat(findEntries(key)).hasSize(3);
	}

	@Test
	@DisplayName("충전한 적 없는 회원이 결제하면 잔액 부족이고 계정도 남지 않는다")
	void insufficientBalanceWithoutBalanceRow() {
		Long attemptId = newAttemptId();
		String key = paymentKey(attemptId);

		assertInsufficientBalance(payment(attemptId, 4_000, 3_000));

		assertThat(countTransactions(key)).isZero();
		assertThat(jdbcTemplate.queryForObject(
				"SELECT count(*) FROM ledger_account WHERE account_type = 'DEPOSIT' AND owner_id = ?",
				Long.class, userId)).isZero();
	}

	@Test
	@DisplayName("결제를 되돌리고 같은 결제를 다시 시도하면 잔액은 한 번만 줄고 거래는 시도별로 구분된다")
	void retryPayment() {
		ledgerRecordService.record(charge(newKey(), 10_000));
		Long firstAttemptId = newAttemptId();
		Long secondAttemptId = newAttemptId();

		assertThat(ledgerRecordService.record(payment(firstAttemptId, 4_000, 3_000)).recorded()).isTrue();
		assertThat(balance()).isEqualTo(3_000);
		assertThat(ledgerRecordService.record(paymentRevert(firstAttemptId, 4_000, 3_000)).recorded()).isTrue();
		assertThat(balance()).isEqualTo(10_000);
		assertThat(ledgerRecordService.record(payment(secondAttemptId, 4_000, 3_000)).recorded()).isTrue();

		assertThat(balance()).isEqualTo(3_000);
		List<String> keys = List.of(paymentKey(firstAttemptId), paymentRevertKey(firstAttemptId),
				paymentKey(secondAttemptId));
		assertThat(keys).extracting(this::findTransaction).containsExactly(
				new Transaction("PAYMENT", "PAYMENT_ATTEMPT", firstAttemptId, PAYMENT_ID),
				new Transaction("PAYMENT_REVERT", "PAYMENT_ATTEMPT", firstAttemptId, PAYMENT_ID),
				new Transaction("PAYMENT", "PAYMENT_ATTEMPT", secondAttemptId, PAYMENT_ID));
		assertThat(keys).allSatisfy(key -> {
			assertThat(findEntries(key)).hasSize(3);
			assertSumIsZero(key);
		});
	}

	@Test
	@DisplayName("정산금을 지급하면 판매자 계정을 만들고 balance_after 없이 기록한다")
	void payout() {
		Long sellerId = userId;
		String key = newKey();
		assertThat(countAccounts("SELLER_PAYABLE", sellerId)).isZero();
		assertThat(countAccounts("PAID_OUT", sellerId)).isZero();

		LedgerRecordResult result = ledgerRecordService.record(LedgerRecordCommand.builder()
				.txType(LedgerTxType.PAYOUT)
				.idempotencyKey(key)
				.refType(LedgerRefType.SETTLEMENT)
				.refId(3L)
				.paymentId(null)
				.orderNo(null)
				.description(null)
				.occurredAt(Instant.now())
				.lines(new LedgerLines(List.of(
						new LedgerLine(AccountType.SELLER_PAYABLE, sellerId, -9_000, null, null),
						new LedgerLine(AccountType.PAID_OUT, sellerId, 9_000, null, null))))
				.build());

		assertThat(result.recorded()).isTrue();
		assertThat(countAccounts("SELLER_PAYABLE", sellerId)).isEqualTo(1);
		assertThat(countAccounts("PAID_OUT", sellerId)).isEqualTo(1);
		assertThat(findEntries(key))
				.extracting(Entry::accountType, Entry::ownerId, Entry::amount, Entry::balanceAfter)
				.containsExactlyInAnyOrder(
						tuple("SELLER_PAYABLE", sellerId, -9_000L, null),
						tuple("PAID_OUT", sellerId, 9_000L, null));
		assertThat(jdbcTemplate.queryForObject("""
				SELECT count(*) FROM ledger_transaction
				WHERE idempotency_key = ? AND payment_id IS NULL AND order_no IS NULL AND description IS NULL
				""", Long.class, key)).isEqualTo(1);
	}

	@Test
	@DisplayName("바깥 트랜잭션이 롤백되면 거래, 기록, 잔액이 모두 남지 않는다")
	void rollbackWithOuterTransaction() {
		String key = newKey();

		transactionTemplate.executeWithoutResult(status -> {
			assertThat(ledgerRecordService.record(charge(key, 10_000)).recorded()).isTrue();
			status.setRollbackOnly();
		});

		assertThat(countTransactions(key)).isZero();
		assertThat(findEntries(key)).isEmpty();
		assertThat(countUserEntries()).isZero();
		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM deposit_balance WHERE user_id = ?",
				Long.class, userId)).isZero();
	}

	private LedgerRecordCommand charge(String key, long amount) {
		return LedgerRecordCommand.builder()
				.txType(LedgerTxType.CHARGE)
				.idempotencyKey(key)
				.refType(LedgerRefType.PAYMENT)
				.refId(1L)
				.occurredAt(Instant.now())
				.lines(new LedgerLines(List.of(
						new LedgerLine(AccountType.PG_PENDING, 0L, -amount, null, null),
						new LedgerLine(AccountType.DEPOSIT, userId, amount, null, null))))
				.build();
	}

	private LedgerRecordCommand command(String key, Long refId, List<LedgerLine> lines) {
		return LedgerRecordCommand.builder()
				.txType(LedgerTxType.CHARGE)
				.idempotencyKey(key)
				.refType(LedgerRefType.PAYMENT)
				.refId(refId)
				.occurredAt(Instant.now())
				.lines(new LedgerLines(lines))
				.build();
	}

	private LedgerLine deposit(long amount) {
		return new LedgerLine(AccountType.DEPOSIT, userId, amount, null, null);
	}

	private static LedgerLine item(Long orderItemId, long amount) {
		return new LedgerLine(AccountType.ESCROW, 0L, amount, orderItemId, null);
	}

	private LedgerRecordCommand payment(Long attemptId, long itemAmount, long shippingFee) {
		return LedgerRecordCommand.builder()
				.txType(LedgerTxType.PAYMENT)
				.idempotencyKey(paymentKey(attemptId))
				.refType(LedgerRefType.PAYMENT_ATTEMPT)
				.refId(attemptId)
				.paymentId(PAYMENT_ID)
				.orderNo("ORDER-1")
				.description("예치금 결제")
				.occurredAt(Instant.now())
				.lines(new LedgerLines(List.of(
						new LedgerLine(AccountType.DEPOSIT, userId, -(itemAmount + shippingFee), null, null),
						new LedgerLine(AccountType.ESCROW, 0L, itemAmount, 10L, null),
						new LedgerLine(AccountType.ESCROW, 0L, shippingFee, null, 20L))))
				.build();
	}

	private LedgerRecordCommand paymentRevert(Long attemptId, long itemAmount, long shippingFee) {
		return LedgerRecordCommand.builder()
				.txType(LedgerTxType.PAYMENT_REVERT)
				.idempotencyKey(paymentRevertKey(attemptId))
				.refType(LedgerRefType.PAYMENT_ATTEMPT)
				.refId(attemptId)
				.paymentId(PAYMENT_ID)
				.orderNo("ORDER-1")
				.description("예치금 결제 되돌리기")
				.occurredAt(Instant.now())
				.lines(new LedgerLines(List.of(
						new LedgerLine(AccountType.ESCROW, 0L, -itemAmount, 10L, null),
						new LedgerLine(AccountType.ESCROW, 0L, -shippingFee, null, 20L),
						new LedgerLine(AccountType.DEPOSIT, userId, itemAmount + shippingFee, null, null))))
				.build();
	}

	private void assertInsufficientBalance(LedgerRecordCommand command) {
		assertThatExceptionOfType(GeneralException.class)
				.isThrownBy(() -> ledgerRecordService.record(command))
				.satisfies(e -> assertThat(e.getErrorCode()).isEqualTo(LedgerErrorStatus.INSUFFICIENT_BALANCE));
	}

	/**
	 * 이미 기록한 멱등키로 다른 내용을 요청하면 LEDGER-002이고, 거래·기록·잔액·계정이 그대로인지 확인합니다.
	 */
	private void assertIdempotencyConflict(LedgerRecordCommand command) {
		Snapshot before = snapshot(command.idempotencyKey());

		assertThatExceptionOfType(GeneralException.class)
				.isThrownBy(() -> ledgerRecordService.record(command))
				.withMessage("같은 요청이 다른 내용으로 이미 처리되었습니다.")
				.satisfies(e -> {
					assertThat(e.getErrorCode()).isEqualTo(LedgerErrorStatus.IDEMPOTENCY_CONFLICT);
					assertThat(e.getErrorCode().getCode()).isEqualTo("LEDGER-002");
					assertThat(e.getErrorCode().getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
				});

		assertThat(snapshot(command.idempotencyKey())).isEqualTo(before);
	}

	private Snapshot snapshot(String key) {
		return new Snapshot(
				jdbcTemplate.queryForMap("SELECT * FROM ledger_transaction WHERE idempotency_key = ?", key),
				findEntries(key),
				balance(),
				jdbcTemplate.queryForObject("SELECT count(*) FROM ledger_transaction", Long.class),
				jdbcTemplate.queryForObject("SELECT count(*) FROM ledger_entry", Long.class),
				jdbcTemplate.queryForObject("SELECT count(*) FROM ledger_account", Long.class));
	}

	private void assertSumIsZero(String key) {
		assertThat(findEntries(key).stream().mapToLong(Entry::amount).sum()).isZero();
	}

	private Long balance() {
		return jdbcTemplate.queryForObject("SELECT balance FROM deposit_balance WHERE user_id = ?", Long.class,
				userId);
	}

	private Long countTransactions(String key) {
		return jdbcTemplate.queryForObject("SELECT count(*) FROM ledger_transaction WHERE idempotency_key = ?",
				Long.class, key);
	}

	private Long countAccounts(String accountType, Long ownerId) {
		return jdbcTemplate.queryForObject(
				"SELECT count(*) FROM ledger_account WHERE account_type = ? AND owner_id = ?",
				Long.class, accountType, ownerId);
	}

	private Long countUserEntries() {
		return jdbcTemplate.queryForObject("""
				SELECT count(*) FROM ledger_entry e JOIN ledger_account a ON a.id = e.account_id
				WHERE a.account_type = 'DEPOSIT' AND a.owner_id = ?
				""", Long.class, userId);
	}

	private Long findTransactionId(String key) {
		return jdbcTemplate.queryForObject("SELECT id FROM ledger_transaction WHERE idempotency_key = ?", Long.class,
				key);
	}

	private Transaction findTransaction(String key) {
		return jdbcTemplate.queryForObject("""
				SELECT tx_type, ref_type, ref_id, payment_id FROM ledger_transaction WHERE idempotency_key = ?
				""", (rs, rowNum) -> new Transaction(rs.getString("tx_type"), rs.getString("ref_type"),
				rs.getLong("ref_id"), rs.getObject("payment_id", Long.class)), key);
	}

	private List<Entry> findEntries(String key) {
		return jdbcTemplate.query("""
				SELECT a.account_type, a.owner_id, e.amount, e.balance_after, e.order_item_id, e.shipping_group_id
				FROM ledger_entry e
				JOIN ledger_transaction t ON t.id = e.transaction_id
				JOIN ledger_account a ON a.id = e.account_id
				WHERE t.idempotency_key = ?
				ORDER BY e.id
				""", (rs, rowNum) -> new Entry(rs.getString("account_type"), rs.getLong("owner_id"),
				rs.getLong("amount"), rs.getObject("balance_after", Long.class),
				rs.getObject("order_item_id", Long.class), rs.getObject("shipping_group_id", Long.class)), key);
	}

	private static String newKey() {
		return "test-" + UUID.randomUUID();
	}

	private static Long newAttemptId() {
		return ATTEMPT_ID_SEQUENCE.incrementAndGet();
	}

	private static String paymentKey(Long attemptId) {
		return "PAYMENT:" + attemptId + ":DEPOSIT";
	}

	private static String paymentRevertKey(Long attemptId) {
		return "PAYMENT_REVERT:" + attemptId;
	}

	private record Transaction(String txType, String refType, Long refId, Long paymentId) {
	}

	private record Snapshot(Map<String, Object> transaction, List<Entry> entries, Long balance, Long transactionCount,
			Long entryCount, Long accountCount) {
	}

	private record Entry(String accountType, Long ownerId, long amount, Long balanceAfter, Long orderItemId,
			Long shippingGroupId) {
	}
}
