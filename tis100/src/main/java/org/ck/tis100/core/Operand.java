package org.ck.tis100.core;

public sealed interface Operand {
  record Literal(int value) implements Operand {
    public Literal {
      Word.require(value, "literal");
    }
  }

  sealed interface Destination extends Operand permits Direction, Special {}

  enum Special implements Destination {
    ACC,
    NIL,
    ANY,
    LAST
  }
}
