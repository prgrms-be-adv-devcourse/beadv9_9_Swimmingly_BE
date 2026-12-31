package com.swimmingly.settlement.ledger.application;

import com.swimmingly.common.exception.GeneralException;
import com.swimmingly.settlement.ledger.application.dto.LedgerRecordCommand;
import com.swimmingly.settlement.ledger.application.dto.LedgerRecordResult;
import com.swimmingly.settlement.ledger.domain.AccountType;
import com.swimmingly.settlement.ledger.domain.DepositBalance;
import com.swimmingly.settlement.ledger.domain.DepositBalanceRepository;
import com.swimmingly.settlement.ledger.domain.LedgerAccount;
import com.swimmingly.settlement.ledger.domain.LedgerAccountRepository;
import com.swimmingly.settlement.ledger.domain.LedgerEntry;
import com.swimmingly.settlement.ledger.domain.LedgerErrorStatus;
import com.swimmingly.settlement.ledger.domain.LedgerLine;
import com.swimmingly.settlement.ledger.domain.LedgerTransaction;
import com.swimmingly.settlement.ledger.domain.LedgerTransactionRepository;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 원장 거래와 예치금 잔액을 함께 기록합니다. 호출한 쪽에 트랜잭션이 있으면 그 트랜잭션에 참여합니다.
 */
@Service
@RequiredArgsConstructor
public class LedgerRecordService {

	private final LedgerTransactionRepository ledgerTransactionRepository;
	private final LedgerAccountRepository ledgerAccountRepository;
	private final DepositBalanceRepository depositBalanceRepository;

	/**
	 * @return 새로 기록하면 새 거래 ID와 true, 같은 멱등키와 같은 내용으로 이미 기록했으면 기존 거래 ID와 false
	 * @throws GeneralException 같은 멱등키로 다른 내용을 이미 기록했으면 IDEMPOTENCY_CONFLICT,
	 *         예치금이 부족하면 INSUFFICIENT_BALANCE
	 */
	@Transactional
	public LedgerRecordResult record(LedgerRecordCommand command) {
		// 1. 거래 저장. 같은 멱등키가 있으면 내용을 비교하고 종료
		LedgerTransaction transaction = createTransaction(command);
		List<LedgerLine> lines = command.lines().values();
		Optional<Long> savedTransactionId = ledgerTransactionRepository.saveIfAbsent(transaction);
		if (savedTransactionId.isEmpty()) {
			return new LedgerRecordResult(findSameTransactionId(transaction, lines), false);
		}
		Long transactionId = savedTransactionId.get();

		// 2. 계정 ID 조회. 회원·스토어 계정이 없으면 생성
		Map<AccountKey, Long> accountIds = resolveAccountIds(lines);

		// 3. 기록 생성. 예치금 줄이면 잔액도 잠그고 변경 (부족하면 전체 롤백)
		List<LedgerEntry> entries = lines.stream()
				.map(line -> createEntry(transactionId, accountIds.get(AccountKey.from(line)), line))
				.toList();

		// 4. 기록 저장
		ledgerTransactionRepository.saveEntries(entries);
		return new LedgerRecordResult(transactionId, true);
	}

	private LedgerTransaction createTransaction(LedgerRecordCommand command) {
		return LedgerTransaction.builder()
				.txType(command.txType())
				.idempotencyKey(command.idempotencyKey())
				.refType(command.refType())
				.refId(command.refId())
				.paymentId(command.paymentId())
				.orderNo(command.orderNo())
				.description(command.description())
				.occurredAt(command.occurredAt())
				.build();
	}

	/**
	 * 같은 멱등키로 기록한 거래의 ID를 찾습니다. 조회만 하며, 내용이 다르면 예외를 던집니다.
	 */
	private Long findSameTransactionId(LedgerTransaction transaction, List<LedgerLine> lines) {
		LedgerTransaction recorded = ledgerTransactionRepository.findByIdempotencyKey(transaction.getIdempotencyKey())
				.orElseThrow(() -> new IllegalStateException("이미 기록한 원장 거래를 찾을 수 없습니다."));
		if (!recorded.hasSameContent(transaction) || !hasSameEntries(recorded.getId(), lines)) {
			throw new GeneralException(LedgerErrorStatus.IDEMPOTENCY_CONFLICT);
		}
		return recorded.getId();
	}

	/**
	 * 순서는 무시하고, 같은 줄이 여러 번 있으면 개수까지 비교합니다.
	 */
	private boolean hasSameEntries(Long transactionId, List<LedgerLine> lines) {
		Map<AccountKey, Long> accountIds = new HashMap<>();
		for (LedgerLine line : lines) {
			AccountKey key = AccountKey.from(line);
			if (accountIds.containsKey(key)) {
				continue;
			}
			Optional<LedgerAccount> account = findAccount(key);
			// 계정이 없으면 그 계정으로 기록한 적이 없으므로 다른 내용입니다.
			if (account.isEmpty()) {
				return false;
			}
			accountIds.put(key, account.get().getId());
		}
		Map<EntryKey, Long> requested = countByKey(
				lines.stream().map(line -> EntryKey.of(accountIds.get(AccountKey.from(line)), line)));
		Map<EntryKey, Long> recorded = countByKey(
				ledgerTransactionRepository.findEntriesByTransactionId(transactionId).stream().map(EntryKey::from));
		return requested.equals(recorded);
	}

	private Map<EntryKey, Long> countByKey(Stream<EntryKey> keys) {
		return keys.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
	}

	/**
	 * 동시에 여러 계정을 만들 때 교착 상태가 생기지 않도록 항상 같은 순서로 처리합니다.
	 */
	private Map<AccountKey, Long> resolveAccountIds(List<LedgerLine> lines) {
		Map<AccountKey, Long> accountIds = new HashMap<>();
		lines.stream()
				.map(AccountKey::from)
				.distinct()
				.sorted(Comparator.comparing(AccountKey::accountType).thenComparing(AccountKey::ownerId))
				.forEach(key -> accountIds.put(key, resolveAccountId(key)));
		return accountIds;
	}

	private Long resolveAccountId(AccountKey key) {
		Optional<LedgerAccount> account = findAccount(key);
		// 시스템 계정은 마이그레이션에서 만들므로 여기서 만들지 않습니다.
		if (account.isEmpty() && !key.accountType().isSystemAccount()) {
			ledgerAccountRepository.saveIfAbsent(LedgerAccount.create(key.accountType(), key.ownerId()));
			account = findAccount(key);
		}
		return account.map(LedgerAccount::getId)
				.orElseThrow(() -> new IllegalStateException("원장 계정을 찾을 수 없습니다. " + key));
	}

	private Optional<LedgerAccount> findAccount(AccountKey key) {
		return ledgerAccountRepository.findByAccountTypeAndOwnerId(key.accountType(), key.ownerId());
	}

	private LedgerEntry createEntry(Long transactionId, Long accountId, LedgerLine line) {
		return LedgerEntry.builder()
				.transactionId(transactionId)
				.accountId(accountId)
				.orderItemId(line.orderItemId())
				.shippingGroupId(line.shippingGroupId())
				.amount(line.amount())
				.balanceAfter(line.accountType() == AccountType.DEPOSIT ? changeBalance(line, accountId) : null)
				.build();
	}

	private Long changeBalance(LedgerLine line, Long accountId) {
		DepositBalance balance = lockBalance(line, accountId);
		if (line.amount() > 0) {
			balance.deposit(line.amount());
		} else {
			balance.withdraw(-line.amount());
		}
		return balance.getBalance();
	}

	private DepositBalance lockBalance(LedgerLine line, Long accountId) {
		Optional<DepositBalance> balance = depositBalanceRepository.findByUserIdForUpdate(line.ownerId());
		if (balance.isPresent()) {
			return balance.get();
		}
		if (line.amount() < 0) {
			throw new GeneralException(LedgerErrorStatus.INSUFFICIENT_BALANCE);
		}
		depositBalanceRepository.saveIfAbsent(DepositBalance.create(line.ownerId(), accountId));
		return depositBalanceRepository.findByUserIdForUpdate(line.ownerId())
				.orElseThrow(() -> new IllegalStateException("예치금 잔액을 찾을 수 없습니다. userId=" + line.ownerId()));
	}

	private record AccountKey(AccountType accountType, Long ownerId) {

		private static AccountKey from(LedgerLine line) {
			return new AccountKey(line.accountType(), line.ownerId());
		}
	}

	private record EntryKey(Long accountId, long amount, Long orderItemId, Long shippingGroupId) {

		private static EntryKey of(Long accountId, LedgerLine line) {
			return new EntryKey(accountId, line.amount(), line.orderItemId(), line.shippingGroupId());
		}

		private static EntryKey from(LedgerEntry entry) {
			return new EntryKey(entry.getAccountId(), entry.getAmount(), entry.getOrderItemId(),
					entry.getShippingGroupId());
		}
	}
}
