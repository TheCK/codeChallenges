package org.ck.tis100.core;

import java.util.List;
import org.ck.tis100.core.Instruction.Jmp;
import org.ck.tis100.core.Instruction.JumpKind;

public record Program(List<Instruction> instructions) {
  public Program {
    instructions = List.copyOf(instructions);
    for (final Instruction instruction : instructions) {
      if (instruction instanceof Jmp(JumpKind _, int target)
          && (target < 0 || target >= instructions.size())) {
        throw new IllegalArgumentException(
            "jump target %d is outside the program".formatted(target));
      }
    }
  }

  public int loc() {
    return instructions.size();
  }
}
