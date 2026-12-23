package org.payments.platform.ledger.domain.model;

import org.payments.platform.ledger.domain.exception.CurrencyMismatchException;
import org.payments.platform.ledger.domain.exception.InvalidAmountException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

public record Money(BigDecimal amount, Currency currency) {
  public Money {
    Objects.requireNonNull(amount, "amount must not be null");
    SupportedCurrency.requireSupported(currency);

    try {
      amount = amount.setScale(currency.getDefaultFractionDigits(), RoundingMode.UNNECESSARY);
    } catch (ArithmeticException e) {
      throw new InvalidAmountException(amount, e);
    }
  }

  public static Money of(BigDecimal amount, String currency) {
    return new Money(amount, SupportedCurrency.parse(currency));
  }

  public Money add(Money other) {
    Objects.requireNonNull(other, "money must not be null");

    requireSameCurrency(other);

    return new Money(amount.add(other.amount), currency);
  }

  public Money subtract(Money other) {
    Objects.requireNonNull(other, "money must not be null");

    requireSameCurrency(other);

    return new Money(amount.subtract(other.amount), currency);
  }

  public Money multiply(BigDecimal coefficient, RoundingMode mode) {
    Objects.requireNonNull(coefficient, "coefficient must not be null");
    Objects.requireNonNull(mode, "mode must not be null");

    BigDecimal multiplied = amount.multiply(coefficient);

    return new Money(multiplied.setScale(currency.getDefaultFractionDigits(), mode), currency);
  }

  public boolean isPositive() {
    return amount.signum() > 0;
  }

  public boolean isNegative() {
    return amount.signum() < 0;
  }

  public boolean isZero() {
    return amount.signum() == 0;
  }

  public boolean isGreaterThan(Money other) {
    requireSameCurrency(other);
    return amount.compareTo(other.amount) > 0;
  }

  public boolean isLessThan(Money other) {
    requireSameCurrency(other);
    return amount.compareTo(other.amount) < 0;
  }

  private void requireSameCurrency(Money other) {
    Objects.requireNonNull(other, "money must not be null");

    if (!currency.equals(other.currency)) {
      throw new CurrencyMismatchException(currency.getCurrencyCode(), other.currency.getCurrencyCode());
    }
  }
}