package org.payments.platform.ledger.domain.exception;

public final class UnsupportedCurrencyException extends DomainException {
  public UnsupportedCurrencyException(String currency) {
    super("Currency %s is not supported".formatted(currency));
  }

  public UnsupportedCurrencyException(String currency, Throwable cause) {
    super("Currency %s is not supported".formatted(currency), cause);
  }
}
