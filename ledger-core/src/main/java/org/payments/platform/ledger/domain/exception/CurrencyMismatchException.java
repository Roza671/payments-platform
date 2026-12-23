package org.payments.platform.ledger.domain.exception;

public final class CurrencyMismatchException extends DomainException {
  public CurrencyMismatchException(String fromCurrency, String toCurrency) {
    super("Currency mismatch: %s and %s".formatted(fromCurrency, toCurrency));
  }
}
