package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.ck.tis100.core.Instruction.Jmp;
import org.ck.tis100.core.Instruction.JumpKind;
import org.ck.tis100.core.Instruction.Neg;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProgramTest {

  @ParameterizedTest
  @ValueSource(ints = {-1, 2})
  void rejectsJumpTargetsOutsideTheProgram(final int target) {
    final List<Instruction> instructions = List.of(new Neg(), new Jmp(JumpKind.JMP, target));

    assertThrows(IllegalArgumentException.class, () -> new Program(instructions));
  }
}
