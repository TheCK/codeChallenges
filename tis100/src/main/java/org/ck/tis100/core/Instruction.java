package org.ck.tis100.core;

import java.util.function.IntPredicate;
import org.ck.tis100.core.Operand.Destination;

public sealed interface Instruction {
  record Mov(Operand src, Destination dst) implements Instruction {}

  record Add(Operand src) implements Instruction {}

  record Sub(Operand src) implements Instruction {}

  record Neg() implements Instruction {}

  record Swp() implements Instruction {}

  record Sav() implements Instruction {}

  record Jmp(JumpKind kind, int target) implements Instruction {}

  record Jro(Operand src) implements Instruction {}

  enum JumpKind {
    JMP(acc -> true),
    JEZ(acc -> acc == 0),
    JNZ(acc -> acc != 0),
    JGZ(acc -> acc > 0),
    JLZ(acc -> acc < 0);

    private final IntPredicate condition;

    JumpKind(final IntPredicate condition) {
      this.condition = condition;
    }

    public boolean isTakenWith(final int acc) {
      return condition.test(acc);
    }
  }
}
