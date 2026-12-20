package org.payments.platform.ledger;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BuildSmokeTest {

  @Test
  void numberTest() {
    int expected = 1;
    int given = 1;

    assertThat(given)
        .isEqualTo(expected);
  }
}
