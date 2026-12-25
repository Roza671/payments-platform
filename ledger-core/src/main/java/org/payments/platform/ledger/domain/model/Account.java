package org.payments.platform.ledger.domain.model;

import org.payments.platform.ledger.domain.exception.InsufficientFundsException;
import org.payments.platform.ledger.domain.exception.InvalidAmountException;

import java.math.BigDecimal;
import java.util.Objects;

public final class Account {
  private final AccountId id;
  private Money balance;

  private Account(AccountId id, Money balance) {
    this.id = id;
    this.balance = balance;
  }

  public static Account open(String currency) {
    return new Account(AccountId.generate(), Money.of(BigDecimal.ZERO, currency));
  }

  public static Account restore(AccountId id, Money balance) {
    Objects.requireNonNull(id, "account id must not be null");
    Objects.requireNonNull(balance, "account balance must not be null");

    if (balance.isNegative()) {
      throw new InvalidAmountException(balance.amount());
    }

    return new Account(id, balance);
  }

  public void deposit(Money amount) {
    requirePositive(amount);

    balance = balance.add(amount);
  }

  public void withdraw(Money amount) {
    requirePositive(amount);

    if (balance.isLessThan(amount)) {
      throw new InsufficientFundsException(id, balance, amount);
    }

    balance = balance.subtract(amount);
  }

  public AccountId getId() {
    return id;
  }

  public Money getBalance() {
    return balance;
  }

  private void requirePositive(Money amount) {
    Objects.requireNonNull(amount, "amount must not be null");

    if (!amount.isPositive()) {
      throw new InvalidAmountException(amount.amount());
    }
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) return true;

    if (!(obj instanceof Account other)) return false;

    return id.equals(other.id);
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }
}
