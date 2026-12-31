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
	 * @return 새로 기록하면 새 거래 ID와 true, 같은 멱등키로 이미 기록했으면 기존 거래 ID와 false
	 */
	@Transactional
	public LedgerRecordResult record(LedgerRecordCommand command) {
		// 1. 거래 저장. 같은 멱등키가 있으면 종료
		Optional<Long> savedTransactionId = ledgerTransactionRepository.saveIfAbsent(createTransaction(command));
		if (savedTransactionId.isEmpty()) {
			return new LedgerRecordResult(findTransactionId(command.idempotencyKey()), false);
		}
		Long transactionId = savedTransactionId.get();
		List<LedgerLine> lines = command.lines().values();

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

	private Long findTransactionId(String idempotencyKey) {
		return ledgerTransactionRepository.findIdByIdempotencyKey(idempotencyKey)
				.orElseThrow(() -> new IllegalStateException("이미 기록한 원장 거래를 찾을 수 없습니다."));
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
}
