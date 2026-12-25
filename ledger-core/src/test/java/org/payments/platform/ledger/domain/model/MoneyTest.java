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

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

public class MoneyTest {

  @ParameterizedTest
  @ValueSource(strings = {"10", "10.0", "10.00"})
  void scalesNormalization(BigDecimal amount) {
    Money given = new Money(amount, SupportedCurrency.parse("USD"));
    Money expected = new Money(new BigDecimal("10.00"), SupportedCurrency.parse("USD"));

    assertEquals(expected, given);
    assertEquals(expected.hashCode(), given.hashCode());
    assertEquals(0, expected.amount().compareTo(given.amount()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"10.005", "0.001"})
  void rejectsAmountWithMoreDigitsThanCurrencyAllows(BigDecimal amount) {

    assertThatThrownBy(() -> new Money(amount, SupportedCurrency.parse("USD")))
        .isExactlyInstanceOf(InvalidAmountException.class)
        .hasMessage("Incorrect amount: %s", amount.toPlainString());
  }

  @Test
  void rejectsUnsupportedCurrency() {
    Currency currency = Currency.getInstance("JPY");
    BigDecimal amount = new BigDecimal("10");

    assertThatThrownBy(() -> new Money(amount, currency))
        .isExactlyInstanceOf(UnsupportedCurrencyException.class)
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
  void rejectsNullCurrencyValue() {
    BigDecimal amount = new BigDecimal("10");

    assertThatThrownBy(() -> new Money(amount, null))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasMessage("currency must not be null");
  }

  @Test
  void rejectsNullAmountValue() {
    Currency currency = SupportedCurrency.parse("USD");

    assertThatThrownBy(() -> new Money(null, currency))
        .isExactlyInstanceOf(NullPointerException.class)
        .hasMessage("amount must not be null");
  }

  @Test
  void rejectsMismatchCurrencyOperation() {
    BigDecimal amount = new BigDecimal("10");
    Money usd = new Money(amount, SupportedCurrency.parse("USD"));
    Money eur = new Money(amount, SupportedCurrency.parse("EUR"));

    assertThatThrownBy(() -> usd.add(eur))
        .isExactlyInstanceOf(CurrencyMismatchException.class)
        .hasMessage("Currency mismatch: %s and %s", usd.currency().getCurrencyCode(), eur.currency().getCurrencyCode());
  }

  @Test
  void differentCurrencyIsNotEquals() {
    BigDecimal amount = new BigDecimal("10");
    Money usd = new Money(amount, SupportedCurrency.parse("USD"));
    Money eur = new Money(amount, SupportedCurrency.parse("EUR"));

    assertNotEquals(usd, eur);
  }

  @Test
  void validAddOperation() {
    Money first = new Money(new BigDecimal("10"), SupportedCurrency.parse("USD"));
    Money second = new Money(new BigDecimal("5"), SupportedCurrency.parse("USD"));

    Money given = first.add(second);

    Money expected = new Money(new BigDecimal("15"), SupportedCurrency.parse("USD"));
    assertEquals(expected, given);
  }

  @Test
  void validSubtractOperation() {
    Money first = new Money(new BigDecimal("10"), SupportedCurrency.parse("USD"));
    Money second = new Money(new BigDecimal("5"), SupportedCurrency.parse("USD"));

    Money given = first.subtract(second);

    Money expected = new Money(new BigDecimal("5"), SupportedCurrency.parse("USD"));
    assertEquals(expected, given);
  }

  @Test
  void rejectsMismatchCurrencyAddOperation() {
    Money first = new Money(new BigDecimal("10"), SupportedCurrency.parse("USD"));
    Money second = new Money(new BigDecimal("5"), SupportedCurrency.parse("EUR"));

    assertThatThrownBy(() -> first.add(second))
        .isExactlyInstanceOf(CurrencyMismatchException.class)
        .hasMessage("Currency mismatch: %s and %s", first.currency().getCurrencyCode(), second.currency().getCurrencyCode());
  }

  @Test
  void rejectsMismatchCurrencySubtractOperation() {
    Money first = new Money(new BigDecimal("10"), SupportedCurrency.parse("USD"));
    Money second = new Money(new BigDecimal("5"), SupportedCurrency.parse("EUR"));

    assertThatThrownBy(() -> first.subtract(second))
        .isExactlyInstanceOf(CurrencyMismatchException.class)
        .hasMessage("Currency mismatch: %s and %s", first.currency().getCurrencyCode(), second.currency().getCurrencyCode());
  }

  @Test
  void npeNullMoneyAddOperation() {
    Money money = new Money(new BigDecimal("10"), SupportedCurrency.parse("USD"));

    assertThatThrownBy(() -> money.add(null))
        .isExactlyInstanceOf(NullPointerException.class);
  }

  @Test
  void rejectsNullMoneySubtractOperation() {
    Money money = new Money(new BigDecimal("10"), SupportedCurrency.parse("USD"));

    assertThatThrownBy(() -> money.subtract(null))
        .isExactlyInstanceOf(NullPointerException.class);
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
  void validMultiplyOperation(BigDecimal amount, BigDecimal coefficient, RoundingMode mode, BigDecimal expected) {
    Money money = new Money(amount, SupportedCurrency.parse("USD"));

    Money given = money.multiply(coefficient, mode);

    assertEquals(expected, given.amount());
  }

  @Test
  void npeNullCoefficientMultiplyOperation() {
    Money money = new Money(new BigDecimal("10"), SupportedCurrency.parse("USD"));


    assertThatThrownBy(() -> money.multiply(null, RoundingMode.CEILING))
        .isExactlyInstanceOf(NullPointerException.class);
  }

  @Test
  void npeNullRoundingModeMultiplyOperation() {
    Money money = new Money(new BigDecimal("10"), SupportedCurrency.parse("USD"));


    assertThatThrownBy(() -> money.multiply(new BigDecimal("0.1"), null))
        .isExactlyInstanceOf(NullPointerException.class);
  }


  @ParameterizedTest
  @CsvSource({
      "0.01, true",
      "0, false",
      "-0.01, false",
  })
  void isPositive(BigDecimal amount, Boolean expected) {
    Money money = new Money(amount, SupportedCurrency.parse("USD"));

    assertEquals(expected, money.isPositive());
  }

  @ParameterizedTest
  @CsvSource({
      "-0.01, true",
      "0.01, false",
      "0, false",
  })
  void isNegative(BigDecimal amount, Boolean expected) {
    Money money = new Money(amount, SupportedCurrency.parse("USD"));

    assertEquals(expected, money.isNegative());
  }

  @ParameterizedTest
  @CsvSource({
      "0, true",
      "-0, true",
      "0.00, true",
      "0.01, false",
      "-0.01, false",
  })
  void isZero(BigDecimal amount, Boolean expected) {
    Money money = new Money(amount, SupportedCurrency.parse("USD"));

    assertEquals(expected, money.isZero());
  }

  @ParameterizedTest
  @CsvSource({
      "10, 5, true",
      "5, 10, false",
      "10, 10, false",
  })
  void isGreaterThan(BigDecimal firstAmount, BigDecimal secondAmount, Boolean expected) {
    Money first = new Money(firstAmount, SupportedCurrency.parse("USD"));
    Money second = new Money(secondAmount, SupportedCurrency.parse("USD"));

    assertEquals(expected, first.isGreaterThan(second));
  }

  @ParameterizedTest
  @CsvSource({
      "5, 10, true",
      "10, 5, false",
      "10, 10, false",
  })
  void isLessThan(BigDecimal firstAmount, BigDecimal secondAmount, Boolean expected) {
    Money first = new Money(firstAmount, SupportedCurrency.parse("USD"));
    Money second = new Money(secondAmount, SupportedCurrency.parse("USD"));

    assertEquals(expected, first.isLessThan(second));
  }

  @Test
  void operationDoesNotChangeObject() {
    Money money = Money.of(new BigDecimal("10.00"), "USD");

    Money afterSubtractOperation = money.subtract(Money.of(new BigDecimal("10"), "USD"));
    Money afterAddOperation = afterSubtractOperation.add(Money.of(new BigDecimal("5"), "USD"));


    BigDecimal expected = new BigDecimal("10.00");
    assertThat(afterAddOperation).isEqualTo(Money.of(expected, "USD"));
  }
}
