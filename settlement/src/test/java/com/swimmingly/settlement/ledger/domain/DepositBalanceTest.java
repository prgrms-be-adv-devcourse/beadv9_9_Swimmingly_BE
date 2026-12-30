package com.swimmingly.settlement.ledger.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.swimmingly.common.exception.GeneralException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DepositBalanceTest {

	private DepositBalance depositBalance;

	@BeforeEach
	void setUp() {
		depositBalance = DepositBalance.create(1L, 10L);
		depositBalance.deposit(10_000);
	}

	@Test
	@DisplayName("입금하면 잔액이 늘어난다")
	void deposit() {
		depositBalance.deposit(5_000);

		assertThat(depositBalance.getBalance()).isEqualTo(15_000);
	}

	@Test
	@DisplayName("출금하면 잔액이 줄어든다")
	void withdraw() {
		depositBalance.withdraw(3_000);

		assertThat(depositBalance.getBalance()).isEqualTo(7_000);
	}

	@Test
	@DisplayName("잔액 전부를 출금하면 0원이 된다")
	void withdrawAll() {
		depositBalance.withdraw(10_000);

		assertThat(depositBalance.getBalance()).isZero();
	}

	@Test
	@DisplayName("잔액보다 1원이라도 많이 출금하면 예외가 발생하고 잔액은 그대로다")
	void withdrawMoreThanBalance() {
		assertThatExceptionOfType(GeneralException.class)
				.isThrownBy(() -> depositBalance.withdraw(10_001))
				.satisfies(e -> assertThat(e.getErrorCode()).isEqualTo(LedgerErrorStatus.INSUFFICIENT_BALANCE));

		assertThat(depositBalance.getBalance()).isEqualTo(10_000);
	}

	@ParameterizedTest
	@ValueSource(longs = {0, -1})
	@DisplayName("0 이하 금액은 입금할 수 없고 잔액은 그대로다")
	void depositNotPositive(long amount) {
		assertThatIllegalArgumentException().isThrownBy(() -> depositBalance.deposit(amount));

		assertThat(depositBalance.getBalance()).isEqualTo(10_000);
	}

	@ParameterizedTest
	@ValueSource(longs = {0, -1})
	@DisplayName("0 이하 금액은 출금할 수 없고 잔액은 그대로다")
	void withdrawNotPositive(long amount) {
		assertThatIllegalArgumentException().isThrownBy(() -> depositBalance.withdraw(amount));

		assertThat(depositBalance.getBalance()).isEqualTo(10_000);
	}
}
