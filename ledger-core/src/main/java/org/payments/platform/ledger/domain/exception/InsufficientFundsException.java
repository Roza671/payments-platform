package org.payments.platform.ledger.domain.exception;

import org.payments.platform.ledger.domain.model.AccountId;
import org.payments.platform.ledger.domain.model.Money;

public final class InsufficientFundsException extends DomainException {
  private final AccountId accountId;
  private final Money balance;
  private final Money requested;

  public InsufficientFundsException(AccountId accountId, Money balance, Money requested) {
    super("Insufficient funds from account %s. Actual balance %s %s, but requested %s %s"
        .formatted(
            accountId.value(),
            balance.amount().toPlainString(), balance.currency().getCurrencyCode(),
            requested.amount().toPlainString(), requested.currency().getCurrencyCode()
        )
    );

    this.accountId = accountId;
    this.balance = balance;
    this.requested = requested;
  }

  public AccountId getAccountId() {
    return accountId;
  }

  public Money getBalance() {
    return balance;
  }

  public Money getRequested() {
    return requested;
  }
}
