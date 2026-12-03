package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.ck.tis100.core.Operand.Literal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OperandTest {

  @ParameterizedTest
  @ValueSource(ints = {-999, 0, 999})
  void literalsHoldValuesWithinTheRegisterRange(final int value) {
    assertEquals(value, new Literal(value).value());
  }

  @ParameterizedTest
  @ValueSource(ints = {-1000, 1000, Integer.MIN_VALUE, Integer.MAX_VALUE})
  void literalsOutsideTheRegisterRangeCannotBeCreated(final int value) {
    assertThrows(IllegalArgumentException.class, () -> new Literal(value));
  }
}
