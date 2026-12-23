package org.payments.platform.ledger.domain.exception;

import java.math.BigDecimal;

public final class InvalidAmountException extends DomainException {
  public InvalidAmountException(BigDecimal amount) {
    super("Incorrect amount: %s".formatted(amount.toPlainString()));
  }

  public InvalidAmountException(BigDecimal amount, Throwable cause) {
    super("Incorrect amount: %s".formatted(amount.toPlainString()), cause);
  }
}
