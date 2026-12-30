package com.swimmingly.settlement.ledger.application;

import com.swimmingly.common.exception.GeneralException;
import com.swimmingly.settlement.ledger.application.LedgerRecordCommand.Line;
import com.swimmingly.settlement.ledger.domain.AccountType;
import com.swimmingly.settlement.ledger.domain.DepositBalance;
import com.swimmingly.settlement.ledger.domain.DepositBalanceRepository;
import com.swimmingly.settlement.ledger.domain.LedgerAccount;
import com.swimmingly.settlement.ledger.domain.LedgerAccountRepository;
import com.swimmingly.settlement.ledger.domain.LedgerEntry;
import com.swimmingly.settlement.ledger.domain.LedgerEntryRepository;
import com.swimmingly.settlement.ledger.domain.LedgerErrorStatus;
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
	private final LedgerEntryRepository ledgerEntryRepository;
	private final DepositBalanceRepository depositBalanceRepository;

	/**
	 * @return 새로 기록하면 true, 같은 멱등키로 이미 기록했으면 false
	 */
	@Transactional
	public boolean record(LedgerRecordCommand command) {
        // 1. 거래 저장. 같은 멱등키가 있으면 종료
		if (!insertTransaction(command)) {
			return false;
		}
		Long transactionId = ledgerTransactionRepository.findIdByIdempotencyKey(command.idempotencyKey())
				.orElseThrow(() -> new IllegalStateException("저장한 원장 거래를 찾을 수 없습니다."));

        // 2. 계정 ID 조회. 회원·스토어 계정이 없으면 생성
        Map<AccountKey, Long> accountIds = resolveAccountIds(command.lines());

        // 3. 기록 생성. 예치금 줄이면 잔액도 잠그고 변경 (부족하면 전체 롤백)
		List<LedgerEntry> entries = command.lines().stream()
				.map(line -> createEntry(transactionId, accountIds.get(AccountKey.from(line)), line))
				.toList();
        
        // 4. 기록 저장
		ledgerEntryRepository.saveAll(entries);
		return true;
	}

	private boolean insertTransaction(LedgerRecordCommand command) {
		return ledgerTransactionRepository.insertIfAbsent(command.txType().name(), command.idempotencyKey(),
				command.refType().name(), command.refId(), command.paymentId(), command.orderNo(),
				command.description(), command.occurredAt()) == 1;
	}

	/**
	 * 동시에 여러 계정을 만들 때 교착 상태가 생기지 않도록 항상 같은 순서로 처리합니다.
	 */
	private Map<AccountKey, Long> resolveAccountIds(List<Line> lines) {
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
		if (account.isEmpty() && key.ownerId() != LedgerRecordCommand.SYSTEM_OWNER_ID) {
			ledgerAccountRepository.insertIfAbsent(key.accountType().name(), key.ownerId());
			account = findAccount(key);
		}
		return account.map(LedgerAccount::getId)
				.orElseThrow(() -> new IllegalStateException("원장 계정을 찾을 수 없습니다. " + key));
	}

	private Optional<LedgerAccount> findAccount(AccountKey key) {
		return ledgerAccountRepository.findByAccountTypeAndOwnerId(key.accountType(), key.ownerId());
	}

	private LedgerEntry createEntry(Long transactionId, Long accountId, Line line) {
		return LedgerEntry.builder()
				.transactionId(transactionId)
				.accountId(accountId)
				.orderItemId(line.orderItemId())
				.shippingGroupId(line.shippingGroupId())
				.amount(line.amount())
				.balanceAfter(line.accountType() == AccountType.DEPOSIT ? changeBalance(line, accountId) : null)
				.build();
	}

	private Long changeBalance(Line line, Long accountId) {
		DepositBalance balance = lockBalance(line, accountId);
		if (line.amount() > 0) {
			balance.deposit(line.amount());
		} else {
			balance.withdraw(-line.amount());
		}
		return balance.getBalance();
	}

	private DepositBalance lockBalance(Line line, Long accountId) {
		Optional<DepositBalance> balance = depositBalanceRepository.findByUserIdForUpdate(line.ownerId());
		if (balance.isPresent()) {
			return balance.get();
		}
		if (line.amount() < 0) {
			throw new GeneralException(LedgerErrorStatus.INSUFFICIENT_BALANCE);
		}
		depositBalanceRepository.insertIfAbsent(line.ownerId(), accountId);
		return depositBalanceRepository.findByUserIdForUpdate(line.ownerId())
				.orElseThrow(() -> new IllegalStateException("예치금 잔액을 찾을 수 없습니다. userId=" + line.ownerId()));
	}

	private record AccountKey(AccountType accountType, Long ownerId) {

		private static AccountKey from(Line line) {
			return new AccountKey(line.accountType(), line.ownerId());
		}
	}
}
