package org.payments.platform.ledger.domain.model;

import java.util.Objects;
import java.util.UUID;

public record AccountId(UUID value) {
  public AccountId {
    Objects.requireNonNull(value, "value must not be null");
  }

  public static AccountId generate() {
    return new AccountId(UUID.randomUUID());
  }
}
