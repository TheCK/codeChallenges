package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.stream.Stream;
import org.ck.tis100.core.Instruction.*;
import org.ck.tis100.core.Operand.Literal;
import org.ck.tis100.core.Operand.Special;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class ProgramParserTest {

  @Test
  void parsesMovWithLiteralSourceAndPortDestination() {
    final Program program = ProgramParser.parse(List.of("MOV 5, RIGHT"));

    assertEquals(List.of(new Mov(new Literal(5), Direction.RIGHT)), program.instructions());
    assertEquals(1, program.loc());
  }

  @Test
  void blankAndCommentOnlyLinesAreNotInstructionsOrLinesOfCode() {
    final Program program =
        ProgramParser.parse(List.of("", "# setup", "NEG", "   ", "  # indented", "SWP"));

    assertEquals(List.of(new Neg(), new Swp()), program.instructions());
    assertEquals(2, program.loc());
  }

  @Test
  void jumpsTargetTheInstructionAfterTheirLabel() {
    final Program program =
        ProgramParser.parse(
            List.of(
                "START:", //
                "MOV UP, ACC",
                "loop: MOV 8,ACC # label and code share a line",
                "JGZ START",
                "jmp Loop",
                "JEZ end",
                "END:"));

    assertEquals(
        List.of(
            new Mov(Direction.UP, Special.ACC),
            new Mov(new Literal(8), Special.ACC),
            new Jmp(JumpKind.JGZ, 0),
            new Jmp(JumpKind.JMP, 1),
            new Jmp(JumpKind.JEZ, 0)),
        program.instructions());
    assertEquals(5, program.loc());
  }

  @ParameterizedTest
  @EnumSource(JumpKind.class)
  void parsesEveryJumpKind(final JumpKind kind) {
    final Program program = ProgramParser.parse(List.of("X:", kind.name() + " X"));

    assertEquals(List.of(new Jmp(kind, 0)), program.instructions());
  }

  static Stream<Arguments> singleInstructions() {
    return Stream.of(
        Arguments.of("ADD 3", new Add(new Literal(3))),
        Arguments.of("ADD LEFT", new Add(Direction.LEFT)),
        Arguments.of("SUB -7", new Sub(new Literal(-7))),
        Arguments.of("SUB ACC", new Sub(Special.ACC)),
        Arguments.of("NEG", new Neg()),
        Arguments.of("SWP", new Swp()),
        Arguments.of("SAV", new Sav()),
        Arguments.of("JRO -1", new Jro(new Literal(-1))),
        Arguments.of("JRO UP", new Jro(Direction.UP)),
        Arguments.of("NOP", new Add(Special.NIL)),
        Arguments.of("MOV ANY, LAST", new Mov(Special.ANY, Special.LAST)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("singleInstructions")
  void parsesEachOpcodeIntoItsInstruction(final String line, final Instruction expected) {
    assertEquals(List.of(expected), ProgramParser.parse(List.of(line)).instructions());
  }

  @ParameterizedTest(name = "\"{0}\"")
  @ValueSource(
      strings = {
        "MOV 5, RIGHT # hi",
        "MOV 5,RIGHT",
        "MOV 5 RIGHT",
        "  MOV   5 ,  RIGHT  ",
        "\tMOV\t5,\tRIGHT",
        "mov 5, right",
        "MOV 5, RIGHT#no space before comment"
      })
  void tokenizesFormattingVariantsTheSameWay(final String line) {
    assertEquals(
        List.of(new Mov(new Literal(5), Direction.RIGHT)),
        ProgramParser.parse(List.of(line)).instructions());
  }

  @Test
  void acceptsLiteralsAtTheEdgesOfTheRegisterRange() {
    final Program program = ProgramParser.parse(List.of("MOV 999, ACC", "ADD -999", "SUB +999"));

    assertEquals(
        List.of(
            new Mov(new Literal(999), Special.ACC),
            new Add(new Literal(-999)),
            new Sub(new Literal(999))),
        program.instructions());
  }

  static Stream<Arguments> invalidPrograms() {
    return Stream.of(
        Arguments.of(List.of("MOVE 5, RIGHT"), 1, "unknown opcode"),
        Arguments.of(List.of("NEG", "", "FOO"), 3, "unknown opcode"),
        Arguments.of(List.of("MOV 5"), 1, "operand"),
        Arguments.of(List.of("MOV 5, RIGHT, LEFT"), 1, "operand"),
        Arguments.of(List.of("ADD"), 1, "operand"),
        Arguments.of(List.of("NEG ACC"), 1, "operand"),
        Arguments.of(List.of("X:", "JMP"), 2, "operand"),
        Arguments.of(List.of("MOV ACC, 5"), 1, "destination"),
        Arguments.of(List.of("MOV BAK, ACC"), 1, "BAK"),
        Arguments.of(List.of("MOV ACC, BAK"), 1, "BAK"),
        Arguments.of(List.of("SUB BAK"), 1, "BAK"),
        Arguments.of(List.of("MOV FOO, ACC"), 1, "operand"),
        Arguments.of(List.of("MOV 99999999999, ACC"), 1, "out of range"),
        Arguments.of(List.of("MOV 1000, ACC"), 1, "out of range"),
        Arguments.of(List.of("NEG", "ADD -1000"), 2, "out of range"),
        Arguments.of(List.of("NEG", ": MOV 1, ACC"), 2, "empty label"),
        Arguments.of(List.of("NEG", "JMP NOWHERE"), 2, "unknown label"),
        Arguments.of(List.of("A:", "NEG", "a: SWP"), 3, "duplicate label"));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("invalidPrograms")
  void rejectsInvalidProgramsNamingTheLine(
      final List<String> lines, final int line, final String reason) {
    final ProgramParseException e =
        assertThrows(ProgramParseException.class, () -> ProgramParser.parse(lines));

    assertEquals(line, e.line());
    assertTrue(e.getMessage().contains("line " + line), e.getMessage());
    assertTrue(e.getMessage().contains(reason), e.getMessage());
  }
}
