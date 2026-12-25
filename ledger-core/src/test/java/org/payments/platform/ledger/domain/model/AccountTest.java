package org.payments.platform.ledger.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.payments.platform.ledger.domain.exception.CurrencyMismatchException;
import org.payments.platform.ledger.domain.exception.InsufficientFundsException;
import org.payments.platform.ledger.domain.exception.InvalidAmountException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

  @Test
  void opensAccount() {
    Account account = Account.open("USD");

    assertThat(account.getBalance()).isEqualTo(usd("0.00"));
  }

  @Test
  void openedAccountsHasDifferentAccountId() {
    Account first = Account.open("USD");
    Account second = Account.open("USD");

    assertThat(second.getId()).isNotEqualTo(first.getId());
  }

  @Test
  void restoresAccount() {
    AccountId accountId = AccountId.generate();
    Money balance = usd("10");

    Account restored = Account.restore(accountId, balance);

    assertThat(restored.getId()).isEqualTo(accountId);
    assertThat(restored.getBalance()).isEqualTo(balance);
  }

  @Test
  void restoresAccountWithZeroBalance() {
    AccountId accountId = AccountId.generate();
    Money balance = usd("0");

    Account restored = Account.restore(accountId, balance);

    assertThat(restored.getId()).isEqualTo(accountId);
    assertThat(restored.getBalance()).isEqualTo(balance);
  }

  @Test
  void rejectsRestoreWithNegativeBalance() {
    AccountId accountId = AccountId.generate();
    Money balance = usd("-10");

    assertThatThrownBy(() -> Account.restore(accountId, balance))
        .isExactlyInstanceOf(InvalidAmountException.class)
        .hasMessage("Incorrect amount: %s", balance.amount().toPlainString())
        .hasNoCause();
  }

  @Test
  void rejectsRestoreWithNullAccountId() {
    Money balance = usd("10");

    assertThatThrownBy(() -> Account.restore(null, balance))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasMessage("account id must not be null")
        .hasNoCause();
  }

  @Test
  void rejectsRestoreWithNullBalance() {
    AccountId accountId = AccountId.generate();

    assertThatThrownBy(() -> Account.restore(accountId, null))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasMessage("account balance must not be null")
        .hasNoCause();
  }

  @Test
  void depositsOperationChangeBalance() {
    Account account = account("0", "USD");
    Money amount = usd("100");

    account.deposit(amount);

    assertThat(account.getBalance())
        .isEqualTo(usd("100"));
  }

  @Test
  void withdrawPartOfBalance() {
    Account account = account("100", "USD");
    Money amount = usd("50");

    account.withdraw(amount);

    assertThat(account.getBalance())
        .isEqualTo(usd("50"));
  }

  @Test
  void withdrawFullBalance() {
    Account account = account("100", "USD");
    Money amount = usd("100");

    account.withdraw(amount);

    assertThat(account.getBalance())
        .isEqualTo(usd("0"));
  }

  @Test
  void rejectsWithdrawMoreThanHaveInBalance() {
    Account account = account("10", "USD");
    Money amount = usd("50");

    assertThatThrownBy(() -> account.withdraw(amount))
        .isExactlyInstanceOf(InsufficientFundsException.class)
        .hasNoCause()
        .hasFieldOrPropertyWithValue("accountId", account.getId())
        .hasFieldOrPropertyWithValue("balance", account.getBalance())
        .hasFieldOrPropertyWithValue("requested", amount)
        .hasMessage(
            "Insufficient funds from account %s. Actual balance %s %s, but requested %s %s",
            account.getId().value(),
            account.getBalance().amount(), account.getBalance().currency(),
            amount.amount(), amount.currency()
        );

    assertThat(account.getBalance()).isEqualTo(usd("10"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"0.00", "-10.00"})
  void rejectsWithdrawInvalidAmount(String amount) {
    Account account = account("10", "USD");
    Money request = usd(amount);

    assertThatThrownBy(() -> account.withdraw(request))
        .isExactlyInstanceOf(InvalidAmountException.class)
        .hasNoCause()
        .hasMessage("Incorrect amount: %s", request.amount().toPlainString());

    assertThat(account.getBalance()).isEqualTo(usd("10"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"0.00", "-10.00"})
  void rejectsDepositInvalidAmount(String amount) {
    Account account = account("10", "USD");
    Money request = usd(amount);

    assertThatThrownBy(() -> account.deposit(request))
        .isExactlyInstanceOf(InvalidAmountException.class)
        .hasNoCause()
        .hasMessage("Incorrect amount: %s", request.amount().toPlainString());

    assertThat(account.getBalance()).isEqualTo(usd("10"));
  }

  @Test
  void rejectsWithdrawMismatchCurrency() {
    Account account = account("10", "EUR");
    Money amount = usd("10");

    assertThatThrownBy(() -> account.withdraw(amount))
        .isExactlyInstanceOf(CurrencyMismatchException.class)
        .hasNoCause()
        .hasMessage("Currency mismatch: %s and %s", account.getBalance().currency(), amount.currency());

    assertThat(account.getBalance()).isEqualTo(eur("10"));
  }

  @Test
  void rejectsDepositMismatchCurrency() {
    Account account = account("10", "EUR");
    Money amount = usd("10");

    assertThatThrownBy(() -> account.deposit(amount))
        .isExactlyInstanceOf(CurrencyMismatchException.class)
        .hasNoCause()
        .hasMessage("Currency mismatch: %s and %s", account.getBalance().currency(), amount.currency());

    assertThat(account.getBalance()).isEqualTo(eur("10"));
  }

  @Test
  void rejectsWithdrawNullAmount() {
    Account account = account("10", "USD");

    assertThatThrownBy(() -> account.withdraw(null))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasNoCause()
        .hasMessage("amount must not be null");

    assertThat(account.getBalance()).isEqualTo(usd("10"));
  }

  @Test
  void rejectsDepositNullAmount() {
    Account account = account("10", "USD");

    assertThatThrownBy(() -> account.deposit(null))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasNoCause()
        .hasMessage("amount must not be null");

    assertThat(account.getBalance()).isEqualTo(usd("10"));
  }

  @Test
  void accountsWithSameIdIsSame() {
    Account first = account("10", "USD");
    Account second = Account.restore(first.getId(), usd("100"));

    assertThat(second).isEqualTo(first);
    assertThat(second).hasSameHashCodeAs(first);
  }

  @Test
  void accountsWithSameBalanceIsDifferent() {
    Account first = account("10", "USD");
    Account second = Account.restore(AccountId.generate(), first.getBalance());

    assertThat(second).isNotEqualTo(first);
  }


  private Money usd(String amount) {
    return Money.of(new BigDecimal(amount), "USD");
  }

  private Money eur(String amount) {
    return Money.of(new BigDecimal(amount), "EUR");
  }

  private Account account(String balance, String currency) {
    return Account.restore(AccountId.generate(), Money.of(new BigDecimal(balance), currency));
  }
}
