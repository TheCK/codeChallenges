package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class T21Test {

  @ParameterizedTest
  @ValueSource(ints = {-42, -0, 0, 1, 1, 2, 3, 5, 8, 13, 21, 34, 55})
  void shouldRunSimpleSampleProgram(final int number) {
    final T21Bench.Running bench =
        new T21Bench()
            .input(Direction.LEFT, number)
            .output(Direction.RIGHT)
            .program("MOV LEFT, ACC", "ADD ACC", "MOV ACC, RIGHT");

    assertEquals(List.of(number * 2), bench.runUntilOutputs(Direction.RIGHT, 1));
  }

  static Stream<Arguments> saturatingPrograms() {
    return Stream.of(
        arguments(List.of("MOV 999, ACC", "ADD 999"), 999),
        arguments(List.of("MOV -999, ACC", "SUB 999"), -999),
        arguments(List.of("MOV 600, ACC", "ADD ACC"), 999),
        arguments(List.of("MOV 600, ACC", "ADD ACC", "ADD ACC"), 999),
        arguments(List.of("MOV -600, ACC", "ADD ACC", "SUB 1", "NEG"), 999));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @MethodSource("saturatingPrograms")
  void accSaturatesAtTheRegisterLimits(final List<String> arithmetic, final int expected) {
    final List<String> source = new ArrayList<>(arithmetic);
    source.add("MOV ACC, RIGHT");

    assertEquals(List.of(expected), rightOutputs(source, 1));
  }

  static Stream<Arguments> complexSampleProvider() {
    final List<Integer> numbers =
        IntStream.generate(() -> new SecureRandom().nextInt(100))
            .limit(500)
            .map(n -> new SecureRandom().nextBoolean() ? n : n * -1)
            .boxed()
            .collect(Collectors.toList());

    return Stream.of(
        arguments(List.of(-1, 0, 1), List.of(-1), List.of(1)),
        arguments(List.of(0, 1, 2, 3), List.of(), List.of(1, 2, 3)),
        arguments(List.of(-0, -1, -2, -3), List.of(-1, -2, -3), List.of()),
        arguments(
            numbers,
            numbers.stream().filter(n -> n < 0).collect(Collectors.toList()),
            numbers.stream().filter(n -> n > 0).collect(Collectors.toList())));
  }

  @ParameterizedTest
  @MethodSource("complexSampleProvider")
  void shouldRunComplexSampleProgram(
      final List<Integer> ups,
      final List<Integer> expectedLefts,
      final List<Integer> expectedRights) {
    final T21Bench.Running bench =
        new T21Bench()
            .input(Direction.UP, ups.toArray(Integer[]::new))
            .output(Direction.LEFT)
            .output(Direction.RIGHT)
            .program(
                "START:",
                "MOV UP, ACC",
                "JGZ POSITIVE",
                "JLZ NEGATIVE",
                "JMP START",
                "POSITIVE:",
                "MOV ACC, RIGHT",
                "JMP START",
                "NEGATIVE:",
                "MOV ACC, LEFT",
                "JMP START");

    bench.runUntil(() ->
        bench.outputs(Direction.RIGHT).size() == expectedRights.size()
            && bench.outputs(Direction.LEFT).size() == expectedLefts.size());

    assertEquals(expectedRights, bench.outputs(Direction.RIGHT));
    assertEquals(expectedLefts, bench.outputs(Direction.LEFT));
  }

  @ParameterizedTest(name = "{0} with ACC={1} taken={2}")
  @CsvSource({
    "JMP, 0, true",
    "JEZ, 0, true",
    "JEZ, 5, false",
    "JNZ, 0, false",
    "JNZ, 5, true",
    "JGZ, 5, true",
    "JGZ, 0, false",
    "JGZ, -5, false",
    "JLZ, -5, true",
    "JLZ, 0, false",
  })
  void conditionalJumpsAreTakenDependingOnAcc(
      final String jump, final int acc, final boolean taken) {
    final List<String> source =
        List.of("MOV " + acc + ", ACC", jump + " TARGET", "MOV 0, RIGHT", "TARGET: MOV 1, RIGHT");

    assertEquals(List.of(taken ? 1 : 0), rightOutputs(source, 1));
  }

  @Test
  void savSwpAndNegMoveValuesBetweenAccAndBak() {
    final List<String> source =
        List.of(
            "MOV 3, ACC",
            "SAV",
            "MOV 7, ACC",
            "SWP",
            "MOV ACC, RIGHT",
            "SWP",
            "NEG",
            "MOV ACC, RIGHT");

    assertEquals(List.of(3, -7), rightOutputs(source, 2));
  }

  @Test
  void runsInstructionThatSharesALineWithALabel() {
    assertEquals(List.of(8), rightOutputs(List.of("L: MOV 8, ACC", "MOV ACC, RIGHT"), 1));
  }

  @Test
  void wrapsToFirstInstructionWhenProgramEndsInALabel() {
    assertEquals(List.of(1, 1), rightOutputs(List.of("MOV 1, RIGHT", "END:"), 2));
  }

  @Test
  void jumpToALabelAtTheEndWrapsToFirstInstruction() {
    assertEquals(
        List.of(1, 1), rightOutputs(List.of("MOV 1, RIGHT", "JMP END", "MOV 2, RIGHT", "END:"), 2));
  }

  @Test
  void nopLeavesAccUnchanged() {
    assertEquals(List.of(3), rightOutputs(List.of("MOV 3, ACC", "NOP", "MOV ACC, RIGHT"), 1));
  }

  @Test
  void jroOffsetCountsInstructionsNotLines() {
    final List<Integer> outputs =
        rightOutputs(List.of("JRO 2", "# not an instruction", "MOV 1, RIGHT", "MOV 2, RIGHT"), 1);

    assertEquals(List.of(2), outputs);
  }

  @Test
  void jroPastTheEndClampsToTheLastInstruction() {
    assertEquals(List.of(2, 2), rightOutputs(List.of("JRO 5", "MOV 1, RIGHT", "MOV 2, RIGHT"), 2));
  }

  @Test
  void jroBeforeTheStartClampsToTheFirstInstruction() {
    assertEquals(List.of(1, 1), rightOutputs(List.of("MOV 1, RIGHT", "JRO -5"), 2));
  }

  @Test
  void aWriteToAWaitingReaderArrivesInTheNextCycle() {
    assertEquals(2, cyclesUntilFirstOutput("MOV 1, RIGHT"));
  }

  @Test
  void nopTakesOneCycle() {
    assertEquals(3, cyclesUntilFirstOutput("NOP", "MOV 1, RIGHT"));
  }

  @Test
  void blankCommentAndLabelOnlyLinesDoNotUseACycle() {
    assertEquals(2, cyclesUntilFirstOutput("# comment", "", "X:", "MOV 1, RIGHT"));
  }

  @Test
  void aJumpTakesOneCycle() {
    assertEquals(3, cyclesUntilFirstOutput("JMP L", "MOV 2, RIGHT", "L: MOV 1, RIGHT"));
  }

  @Test
  void aRelativeJumpTakesOneCycle() {
    assertEquals(3, cyclesUntilFirstOutput("JRO 2", "MOV 2, RIGHT", "MOV 1, RIGHT"));
  }

  @Test
  void eachValueWrittenToAWaitingReaderTakesTwoCycles() {
    final T21Bench.Running bench = new T21Bench().output(Direction.RIGHT).program("MOV 1, RIGHT");

    assertEquals(4, bench.cyclesUntilOutputs(Direction.RIGHT, 2));
    assertEquals(6, bench.cyclesUntilOutputs(Direction.RIGHT, 3));
  }

  @Test
  void readsFromAnyInLeftRightUpDownOrder() {
    final T21Bench.Running bench =
        new T21Bench()
            .input(Direction.DOWN, 4)
            .input(Direction.UP, 3)
            .input(Direction.RIGHT, 2)
            .input(Direction.LEFT, 1)
            .output(Direction.DOWN)
            .program("MOV ANY, DOWN");

    assertEquals(List.of(1, 2, 3, 4), bench.runUntilOutputs(Direction.DOWN, 4));
  }

  @Test
  void aWriteToAnyGoesToTheNeighbourThatReadsItAndLastPointsThere() {
    final T21Bench.Running bench =
        new T21Bench().output(Direction.RIGHT).program("MOV 1, ANY", "MOV 2, LAST");

    assertEquals(List.of(1, 2), bench.runUntilOutputs(Direction.RIGHT, 2));
  }

  @Test
  void aWriteToOneDirectionLeavesLastWhereTheWriteToAnyWent() {
    // Both outputs read every cycle; RIGHT is declared first, so it gets the write to ANY.
    final T21Bench.Running bench =
        new T21Bench()
            .output(Direction.RIGHT)
            .output(Direction.DOWN)
            .program("MOV 1, ANY", "MOV 2, DOWN", "MOV 3, LAST");

    assertEquals(List.of(1, 3), bench.runUntilOutputs(Direction.RIGHT, 2));
    assertEquals(List.of(2), bench.outputs(Direction.DOWN));
  }

  @Test
  void lastBeforeAnyAnyReadOrWriteActsLikeNil() {
    final T21Bench.Running bench =
        new T21Bench()
            .input(Direction.LEFT, 9)
            .output(Direction.RIGHT)
            .program("MOV 5, LAST", "MOV 3, ACC", "MOV LAST, ACC", "ADD 7", "MOV ACC, RIGHT");

    assertEquals(NodeState.RUN, bench.cycle(), "the write to LAST is discarded, like NIL");
    assertEquals(NodeState.RUN, bench.cycle());
    assertEquals(NodeState.RUN, bench.cycle(), "the read from LAST gives 0 without reading LEFT");
    assertEquals(List.of(7), bench.runUntilOutputs(Direction.RIGHT, 1));
  }

  @Test
  void aNodeThatOnlyJumpsIsRunningEveryCycle() {
    final T21Bench.Running bench = new T21Bench().program("L: JMP L");

    for (int cycle = 0; cycle < 5; ++cycle) {
      assertEquals(NodeState.RUN, bench.cycle(), "cycle " + cycle);
    }
  }

  @Test
  void readingAnEmptyPortIsInReadStateUntilAValueArrives() {
    final T21Bench.Running bench =
        new T21Bench().input(Direction.LEFT, 1).program("MOV LEFT, ACC", "JRO LEFT");

    assertEquals(NodeState.READ, bench.cycle(), "the input's value is not readable yet");
    assertEquals(NodeState.RUN, bench.cycle());
    assertEquals(NodeState.READ, bench.cycle(), "the input is exhausted");
  }

  @Test
  void aNodeWithoutInstructionsIsIdle() {
    assertEquals(NodeState.IDLE, new T21Bench().program("# only a comment").cycle());
  }

  @Test
  void eachCycleRunsOneInstructionStartingAtTheFirstCycle() {
    final T21Bench.Running bench =
        new T21Bench().output(Direction.RIGHT).program("MOV 4, ACC", "MOV ACC, RIGHT");

    assertEquals(NodeState.RUN, bench.cycle(), "MOV 4, ACC");
    assertEquals(NodeState.WRITE, bench.cycle(), "MOV ACC, RIGHT offers the value");
    assertEquals(NodeState.WRITE, bench.cycle(), "the output takes it");
    assertEquals(List.of(4), bench.outputs(Direction.RIGHT));
  }

  @Test
  void aMoveIntoARegisterRunsButAMoveIntoAPortWaitsInWriteState() {
    final T21Bench.Running bench =
        new T21Bench().program("MOV 1, ACC", "MOV 2, NIL", "MOV 3, RIGHT");

    assertEquals(NodeState.RUN, bench.cycle());
    assertEquals(NodeState.RUN, bench.cycle());
    assertEquals(NodeState.WRITE, bench.cycle());
  }

  @Test
  void aMoveIntoAnyWaitsInWriteStateOnceItPlacesTheValue() {
    final T21Bench.Running bench =
        new T21Bench().output(Direction.DOWN).program("MOV 1, ANY", "NOP");

    assertEquals(NodeState.WRITE, bench.cycle(), "the value is offered");
    assertEquals(NodeState.WRITE, bench.cycle(), "the output takes the value");
    assertEquals(List.of(1), bench.outputs(Direction.DOWN));
  }

  @Test
  void aWriterIsReleasedInTheCycleAfterItsValueIsTaken() {
    final T21Bench.Running bench =
        new T21Bench().output(Direction.RIGHT).program("MOV 1, RIGHT", "NOP");

    assertEquals(NodeState.WRITE, bench.cycle(), "the value is offered");
    assertEquals(NodeState.WRITE, bench.cycle(), "the output takes the value");
    assertEquals(List.of(1), bench.outputs(Direction.RIGHT));
    assertEquals(NodeState.RUN, bench.cycle(), "released: runs the NOP");
  }

  @Test
  void aMoveBetweenPortsReleasesTheUpstreamWriterBeforeItsOwnWriteIsTaken() {
    final T21Bench.Running bench =
        new T21Bench().input(Direction.UP, 5, 6).output(Direction.DOWN).program("MOV UP, DOWN");

    assertEquals(5, bench.cyclesUntilOutputs(Direction.DOWN, 2));
    assertEquals(List.of(5, 6), bench.outputs(Direction.DOWN));
  }

  private static int cyclesUntilFirstOutput(final String... source) {
    return new T21Bench()
        .output(Direction.RIGHT)
        .program(source)
        .cyclesUntilOutputs(Direction.RIGHT, 1);
  }

  private static List<Integer> rightOutputs(final List<String> source, final int count) {
    return new T21Bench()
        .output(Direction.RIGHT)
        .program(source.toArray(String[]::new))
        .runUntilOutputs(Direction.RIGHT, count);
  }
}
