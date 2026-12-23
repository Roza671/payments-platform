package org.payments.platform.ledger.domain.model;

import org.payments.platform.ledger.domain.exception.UnsupportedCurrencyException;

import java.util.Currency;
import java.util.Objects;
import java.util.Set;

public final class SupportedCurrency {

  private static final Set<Currency> currencies = Set.of(
      Currency.getInstance("USD"),
      Currency.getInstance("EUR"),
      Currency.getInstance("UAH")
  );

  private SupportedCurrency() {
  }

  public static Currency requireSupported(Currency currency) {
    Objects.requireNonNull(currency, "currency must not be null");

    if (currencies.contains(currency)) {
      return currency;
    }

    throw new UnsupportedCurrencyException(currency.getCurrencyCode());
  }

  public static Currency parse(String currency) {
    Objects.requireNonNull(currency, "currency must not be null");

    try {
      return requireSupported(Currency.getInstance(currency));
    } catch (IllegalArgumentException e) {
      throw new UnsupportedCurrencyException(currency, e);
    }
  }
}
