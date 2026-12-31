package com.swimmingly;

import static org.assertj.core.api.Assertions.assertThat;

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
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 스레드마다 따로 커밋해야 하므로 테스트에 @Transactional을 붙이지 않습니다.
 * LedgerRecordServiceTest와 DB를 함께 쓰므로 회원 ID와 멱등키가 겹치지 않게 합니다.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class LedgerRecordServiceConcurrencyTest {

	private static final AtomicLong USER_ID_SEQUENCE = new AtomicLong(1_000_000);
	private static final AtomicLong ATTEMPT_ID_SEQUENCE = new AtomicLong(1_000_000);
	private static final long TIMEOUT_SECONDS = 30;

	@Autowired
	private LedgerRecordService ledgerRecordService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Long userId;

	@BeforeEach
	void setUp() {
		userId = USER_ID_SEQUENCE.incrementAndGet();
	}

	@Test
	@DisplayName("같은 멱등키로 동시에 100번 충전해도 한 번만 기록한다")
	void sameIdempotencyKey() throws Exception {
		String key = newKey();

		List<Result> results = recordConcurrently(Collections.nCopies(100, charge(key, 10_000)));

		assertThat(results).extracting(Result::error).containsOnlyNulls();
		assertThat(results).hasSize(100).filteredOn(Result::recorded).hasSize(1);
		assertThat(countTransactions(key)).isEqualTo(1);
		assertThat(results).extracting(Result::transactionId).containsOnly(findTransactionId(key));
		assertThat(balance()).isEqualTo(10_000);
		assertLedgerMatches(key);
	}

	@Test
	@DisplayName("같은 멱등키로 금액이 다른 충전 2건이 동시에 오면 1건만 기록하고 나머지는 LEDGER-002다")
	void sameIdempotencyKeyWithDifferentAmounts() throws Exception {
		String key = newKey();

		List<Result> results = recordConcurrently(List.of(charge(key, 10_000), charge(key, 5_000)));

		assertThat(results).filteredOn(Result::recorded)
				.singleElement()
				.extracting(Result::transactionId)
				.isEqualTo(findTransactionId(key));
		assertThat(results).filteredOn(result -> !result.recorded())
				.singleElement()
				.extracting(Result::error)
				.isInstanceOfSatisfying(GeneralException.class,
						e -> assertThat(e.getErrorCode()).isEqualTo(LedgerErrorStatus.IDEMPOTENCY_CONFLICT));
		assertThat(countTransactions(key)).isEqualTo(1);
		assertThat(balance()).isEqualTo(results.getFirst().recorded() ? 10_000 : 5_000);
		assertLedgerMatches(key);
	}

	@Test
	@DisplayName("잔액만큼의 결제 2건이 동시에 오면 1건만 성공하고 나머지는 잔액 부족이다")
	void concurrentPayments() throws Exception {
		String chargeKey = newKey();
		assertThat(ledgerRecordService.record(charge(chargeKey, 10_000)).recorded()).isTrue();
		Long firstAttemptId = ATTEMPT_ID_SEQUENCE.incrementAndGet();
		Long secondAttemptId = ATTEMPT_ID_SEQUENCE.incrementAndGet();
		String firstKey = paymentKey(firstAttemptId);
		String secondKey = paymentKey(secondAttemptId);

		List<Result> results = recordConcurrently(
				List.of(payment(firstAttemptId, 10_000), payment(secondAttemptId, 10_000)));

		assertThat(results).filteredOn(Result::recorded).hasSize(1);
		assertThat(results).filteredOn(result -> !result.recorded())
				.singleElement()
				.extracting(Result::error)
				.isInstanceOfSatisfying(GeneralException.class,
						e -> assertThat(e.getErrorCode()).isEqualTo(LedgerErrorStatus.INSUFFICIENT_BALANCE));
		assertThat(balance()).isZero();

		boolean firstSucceeded = results.getFirst().recorded();
		assertThat(countTransactions(firstSucceeded ? secondKey : firstKey)).isZero();
		assertLedgerMatches(chargeKey, firstSucceeded ? firstKey : secondKey);
	}

	@Test
	@DisplayName("처음 충전하는 회원에게 충전 2건이 동시에 와도 계정과 잔액은 하나씩 만들고 모두 더한다")
	void concurrentFirstCharges() throws Exception {
		String firstKey = newKey();
		String secondKey = newKey();

		List<Result> results = recordConcurrently(List.of(charge(firstKey, 10_000), charge(secondKey, 5_000)));

		assertThat(results).extracting(Result::error).containsOnlyNulls();
		assertThat(results).extracting(Result::recorded).containsExactly(true, true);
		assertThat(jdbcTemplate.queryForObject(
				"SELECT count(*) FROM ledger_account WHERE account_type = 'DEPOSIT' AND owner_id = ?",
				Long.class, userId)).isEqualTo(1);
		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM deposit_balance WHERE user_id = ?",
				Long.class, userId)).isEqualTo(1);
		assertThat(balance()).isEqualTo(15_000);
		assertLedgerMatches(firstKey, secondKey);
	}

	/**
	 * 모든 스레드가 준비되면 동시에 기록합니다. 결과는 요청 순서대로 반환하고, 제한 시간을 넘으면 실패합니다.
	 */
	private List<Result> recordConcurrently(List<LedgerRecordCommand> commands) throws Exception {
		CountDownLatch ready = new CountDownLatch(commands.size());
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(commands.size());
		try {
			List<Future<LedgerRecordResult>> futures = new ArrayList<>();
			for (LedgerRecordCommand command : commands) {
				futures.add(executor.submit(() -> {
					ready.countDown();
					start.await();
					return ledgerRecordService.record(command);
				}));
			}
			assertThat(ready.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)).as("모든 스레드 준비").isTrue();
			start.countDown();

			long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
			List<Result> results = new ArrayList<>();
			for (Future<LedgerRecordResult> future : futures) {
				results.add(getResult(future, deadline - System.nanoTime()));
			}
			return results;
		} finally {
			executor.shutdownNow();
		}
	}

	private Result getResult(Future<LedgerRecordResult> future, long timeoutNanos) throws Exception {
		try {
			LedgerRecordResult result = future.get(timeoutNanos, TimeUnit.NANOSECONDS);
			return new Result(result.transactionId(), result.recorded(), null);
		} catch (ExecutionException e) {
			return new Result(null, false, e.getCause());
		}
	}

	/**
	 * 회원 잔액이 DEPOSIT 기록 합계와 같고, 주어진 거래가 모두 기록됐으며 거래별 합계가 0원인지 확인합니다.
	 */
	private void assertLedgerMatches(String... recordedKeys) {
		assertThat(jdbcTemplate.queryForObject("""
				SELECT sum(e.amount) FROM ledger_entry e JOIN ledger_account a ON a.id = e.account_id
				WHERE a.account_type = 'DEPOSIT' AND a.owner_id = ?
				""", Long.class, userId)).isEqualTo(balance());

		Map<String, Long> sums = new HashMap<>();
		for (String key : recordedKeys) {
			// 기록이 없으면 합계가 0이 아니라 null입니다.
			sums.put(key, jdbcTemplate.queryForObject("""
					SELECT sum(e.amount) FROM ledger_entry e JOIN ledger_transaction t ON t.id = e.transaction_id
					WHERE t.idempotency_key = ?
					""", Long.class, key));
		}
		assertThat(sums).hasSize(recordedKeys.length).allSatisfy((key, sum) -> assertThat(sum).isZero());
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

	private LedgerRecordCommand payment(Long attemptId, long amount) {
		return LedgerRecordCommand.builder()
				.txType(LedgerTxType.PAYMENT)
				.idempotencyKey(paymentKey(attemptId))
				.refType(LedgerRefType.PAYMENT_ATTEMPT)
				.refId(attemptId)
				.occurredAt(Instant.now())
				.lines(new LedgerLines(List.of(
						new LedgerLine(AccountType.DEPOSIT, userId, -amount, null, null),
						new LedgerLine(AccountType.ESCROW, 0L, amount, 10L, null))))
				.build();
	}

	private Long balance() {
		return jdbcTemplate.queryForObject("SELECT balance FROM deposit_balance WHERE user_id = ?", Long.class,
				userId);
	}

	private Long countTransactions(String key) {
		return jdbcTemplate.queryForObject("SELECT count(*) FROM ledger_transaction WHERE idempotency_key = ?",
				Long.class, key);
	}

	private Long findTransactionId(String key) {
		return jdbcTemplate.queryForObject("SELECT id FROM ledger_transaction WHERE idempotency_key = ?", Long.class,
				key);
	}

	private static String newKey() {
		return "concurrency-" + UUID.randomUUID();
	}

	private static String paymentKey(Long attemptId) {
		return "PAYMENT:" + attemptId + ":DEPOSIT";
	}

	private record Result(Long transactionId, boolean recorded, Throwable error) {
	}
}
