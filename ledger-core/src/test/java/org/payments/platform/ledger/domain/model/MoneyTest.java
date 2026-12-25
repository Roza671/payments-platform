package org.payments.platform.ledger.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.payments.platform.ledger.domain.exception.CurrencyMismatchException;
import org.payments.platform.ledger.domain.exception.InvalidAmountException;
import org.payments.platform.ledger.domain.exception.UnsupportedCurrencyException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

  @ParameterizedTest
  @ValueSource(strings = {"10", "10.0", "10.00", "10.000"})
  void scalesNormalization(String amount) {
    Money given = usd(amount);
    Money expected = usd("10.00");

    assertThat(given).isEqualTo(expected);
    assertThat(given.hashCode()).isEqualTo(expected.hashCode());
    assertThat(expected.amount().compareTo(given.amount())).isEqualTo(0);
  }

  @ParameterizedTest
  @ValueSource(strings = {"10.005", "0.001"})
  void rejectsAmountWithMoreDigitsThanCurrencyAllows(BigDecimal amount) {

    assertThatThrownBy(() -> Money.of(amount, "USD"))
        .isExactlyInstanceOf(InvalidAmountException.class)
        .hasCauseExactlyInstanceOf(ArithmeticException.class)
        .hasMessage("Incorrect amount: %s", amount.toPlainString());
  }

  @Test
  void rejectsUnsupportedCurrency() {
    Currency currency = Currency.getInstance("JPY");
    BigDecimal amount = new BigDecimal("10");

    assertThatThrownBy(() -> new Money(amount, currency))
        .isExactlyInstanceOf(UnsupportedCurrencyException.class)
        .hasNoCause()
        .hasMessage("Currency %s is not supported", currency);
  }

  @ParameterizedTest
  @ValueSource(strings = {"USDD", "usd"})
  void rejectsUnknownCurrencyCodes(String currency) {
    assertThatThrownBy(() -> SupportedCurrency.parse(currency))
        .isExactlyInstanceOf(UnsupportedCurrencyException.class)
        .hasMessage("Currency %s is not supported", currency)
        .hasCauseExactlyInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsNullCurrency() {
    BigDecimal amount = new BigDecimal("10");

    assertThatThrownBy(() -> new Money(amount, null))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasMessage("currency must not be null");
  }

  @Test
  void rejectsNullAmount() {
    Currency currency = SupportedCurrency.parse("USD");

    assertThatThrownBy(() -> new Money(null, currency))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasMessage("amount must not be null");
  }

  @Test
  void differentCurrencyIsNotEquals() {
    Money usd = usd("10");
    Money eur = eur("10");

    assertThat(usd).isNotEqualTo(eur);
  }

  @Test
  void addsAmountsInSameCurrency() {
    Money first = usd("10");
    Money second = usd("5");

    Money given = first.add(second);

    Money expected = usd("15");
    assertThat(given).isEqualTo(expected);
  }

  @Test
  void subtractsAmountsInSameCurrency() {
    Money first = usd("10");
    Money second = usd("5");

    Money given = first.subtract(second);

    Money expected = usd("5");
    assertThat(given).isEqualTo(expected);
  }

  @Test
  void rejectsMismatchCurrencyAdd() {
    Money first = usd("10");
    Money second = eur("5");

    assertThatThrownBy(() -> first.add(second))
        .isExactlyInstanceOf(CurrencyMismatchException.class)
        .hasMessage("Currency mismatch: %s and %s", first.currency().getCurrencyCode(), second.currency().getCurrencyCode());
  }

  @Test
  void rejectsMismatchCurrencySubtract() {
    Money first = usd("10");
    Money second = eur("5");

    assertThatThrownBy(() -> first.subtract(second))
        .isExactlyInstanceOf(CurrencyMismatchException.class)
        .hasMessage("Currency mismatch: %s and %s", first.currency().getCurrencyCode(), second.currency().getCurrencyCode());
  }

  @Test
  void rejectsNullOnAdd() {
    Money money = usd("10");

    assertThatThrownBy(() -> money.add(null))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasMessage("other must not be null");
  }

  @Test
  void rejectsNullMoneySubtract() {
    Money money = usd("10");

    assertThatThrownBy(() -> money.subtract(null))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasMessage("other must not be null");
  }

  @ParameterizedTest
  @CsvSource({
      "10.00, 0.0125, HALF_EVEN, 0.12",
      "10.00, 0.0125, HALF_UP, 0.13",
      "10.00, 0.0125, DOWN, 0.12",
      "10.00, 0.0135, HALF_EVEN, 0.14",
      "100.00, 0.015, HALF_EVEN, 1.50",
      "-10.00, 0.0125, DOWN, -0.12",
      "-10.00, 0.0125, FLOOR, -0.13",
      "10.00, 0.0001, HALF_EVEN, 0.00",
  })
  void multiplyAmountsInSameCurrency(String amount, BigDecimal coefficient, RoundingMode mode, BigDecimal expected) {
    Money money = usd(amount);

    Money given = money.multiply(coefficient, mode);

    assertThat(given.amount()).isEqualTo(expected);
  }

  @Test
  void multiplyNullCoefficient() {
    Money money = usd("10");


    assertThatThrownBy(() -> money.multiply(null, RoundingMode.CEILING))
        .isExactlyInstanceOf(NullPointerException.class);
  }

  @Test
  void multiplyNullRoundingMode() {
    Money money = usd("10");


    assertThatThrownBy(() -> money.multiply(new BigDecimal("0.1"), null))
        .isExactlyInstanceOf(NullPointerException.class);
  }


  @ParameterizedTest
  @CsvSource({
      "0.01, true",
      "0, false",
      "-0.01, false",
  })
  void isPositive(String amount, boolean expected) {
    Money money = usd(amount);

    assertThat(money.isPositive()).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({
      "-0.01, true",
      "0.01, false",
      "0, false",
  })
  void isNegative(String amount, boolean expected) {
    Money money = usd(amount);

    assertThat(money.isNegative()).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({
      "0, true",
      "-0, true",
      "0.00, true",
      "0.01, false",
      "-0.01, false",
  })
  void isZero(String amount, boolean expected) {
    Money money = usd(amount);

    assertThat(money.isZero()).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({
      "10, 5, true",
      "5, 10, false",
      "10, 10, false",
  })
  void isGreaterThan(String firstAmount, String secondAmount, boolean expected) {
    Money first = usd(firstAmount);
    Money second = usd(secondAmount);

    assertThat(first.isGreaterThan(second)).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({
      "5, 10, true",
      "10, 5, false",
      "10, 10, false",
  })
  void isLessThan(String firstAmount, String secondAmount, boolean expected) {
    Money first = usd(firstAmount);
    Money second = usd(secondAmount);

    assertThat(first.isLessThan(second)).isEqualTo(expected);
  }

  @Test
  void isLessThanMismatchCurrency() {
    Money usd = usd("10");
    Money eur = eur("10");

    assertThatThrownBy(() -> usd.isLessThan(eur))
        .isExactlyInstanceOf(CurrencyMismatchException.class)
        .hasMessage("Currency mismatch: %s and %s", usd.currency(), eur.currency());
  }

  @Test
  void isGreaterThanMismatchCurrency() {
    Money usd = usd("10");
    Money eur = eur("10");

    assertThatThrownBy(() -> usd.isGreaterThan(eur))
        .isExactlyInstanceOf(CurrencyMismatchException.class)
        .hasMessage("Currency mismatch: %s and %s", usd.currency(), eur.currency());
  }

  @Test
  void isGreaterThanNullMoney() {
    Money usd = usd("10");

    assertThatThrownBy(() -> usd.isGreaterThan(null))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasMessage("other must not be null");
  }

  @Test
  void operationDoesNotChangeObject() {
    Money money = usd("10.00");

    Money result = money.subtract(Money.of(new BigDecimal("10"), "USD"));

    BigDecimal expected = new BigDecimal("0.00");
    assertThat(result).isEqualTo(Money.of(expected, "USD"));
    assertThat(money.amount()).isEqualTo(new BigDecimal("10.00"));
  }

  @Test
  void operationsCanMakeNegativeMoney() {
    Money usd = usd("5");

    Money result = usd.subtract(usd("10"));

    assertThat(result.amount()).isEqualTo(new BigDecimal("-5.00"));
  }

  private Money usd(String amount) {
    return Money.of(new BigDecimal(amount), "USD");
  }

  private Money eur(String amount) {
    return Money.of(new BigDecimal(amount), "EUR");
  }

}
