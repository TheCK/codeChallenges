package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.security.SecureRandom;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

public class T21Test {

  @ParameterizedTest
  @ValueSource(ints = {-42, -0, 0, 1, 1, 2, 3, 5, 8, 13, 21, 34, 55})
  public void shouldRunSimpleSampleProgram(final int number) {
    final Port left = new Port();
    final Port right = new Port();

    final Map<Direction, Port> ports = Map.of(Direction.LEFT, left, Direction.RIGHT, right);
    left.write(number, 0, () -> {});

    final T21 node = t21(ports, "MOV LEFT, ACC", "ADD ACC", "MOV ACC, RIGHT");
    node.step(1);
    node.step(2);
    node.step(3);

    final OptionalInt read = right.read(Integer.MAX_VALUE);

    assertTrue(read.isPresent());
    assertEquals(number * 2, read.getAsInt());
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

    assertEquals(List.of(expected), rightOutputs(source, source.size()));
  }

  public static Stream<Arguments> complexSampleProvider() {
    final List<Integer> numbers =
        IntStream.generate(() -> new SecureRandom().nextInt(100))
            .limit(500)
            .map(n -> new SecureRandom().nextBoolean() ? n : n * -1)
            .boxed()
            .collect(Collectors.toList());

    return Stream.of(
        arguments(
            Arrays.asList(-1, 0, 1),
            Collections.singletonList(-1),
            Collections.singletonList(1),
            50),
        arguments(Arrays.asList(0, 1, 2, 3), Collections.emptyList(), Arrays.asList(1, 2, 3), 50),
        arguments(
            Arrays.asList(-0, -1, -2, -3), Arrays.asList(-1, -2, -3), Collections.emptyList(), 50),
        arguments(
            numbers,
            numbers.stream().filter(n -> n < 0).collect(Collectors.toList()),
            numbers.stream().filter(n -> n > 0).collect(Collectors.toList()),
            numbers.size() * 5));
  }

  @ParameterizedTest
  @MethodSource("complexSampleProvider")
  void shouldRunComplexSampleProgram(
      final List<Integer> ups,
      final List<Integer> expectedLefts,
      final List<Integer> expectedRights,
      final int maxSteps) {
    final Port up = new Port();
    final Port left = new Port();
    final Port right = new Port();

    final HashMap<Direction, Port> ports = new HashMap<>();
    ports.put(Direction.UP, up);
    ports.put(Direction.LEFT, left);
    ports.put(Direction.RIGHT, right);

    final T21 node =
        t21(
            ports,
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

    final List<Integer> rights = new ArrayList<>();
    final List<Integer> lefts = new ArrayList<>();

    int step = 0;
    int upCount = 0;
    while ((!rights.equals(expectedRights) || !lefts.equals(expectedLefts)) && step < maxSteps) {

      if (upCount < ups.size() && up.write(ups.get(upCount), step, () -> {})) {
        ++upCount;
      }

      node.step(step + 1);

      final OptionalInt maybeRight = right.read(Integer.MAX_VALUE);
      if (maybeRight.isPresent()) {
        rights.add(maybeRight.getAsInt());
      }

      final OptionalInt maybeLeft = left.read(Integer.MAX_VALUE);
      if (maybeLeft.isPresent()) {
        lefts.add(maybeLeft.getAsInt());
      }

      ++step;
    }

    if (step >= maxSteps) {
      fail();
    }
  }

  private static T21 t21(final Map<Direction, Port> ports, final String... source) {
    return new T21(ProgramParser.parse(List.of(source)), ports);
  }

  private static List<Integer> rightOutputs(final List<String> source, final int cycles) {
    final Port right = new Port();
    final T21 node = t21(Map.of(Direction.RIGHT, right), source.toArray(String[]::new));

    final List<Integer> outputs = new ArrayList<>();
    for (int cycle = 1; cycle <= cycles; ++cycle) {
      node.step(cycle);
      right.read(Integer.MAX_VALUE).ifPresent(outputs::add);
    }
    return outputs;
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

    assertEquals(List.of(taken ? 1 : 0), rightOutputs(source, 3));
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

    assertEquals(List.of(3, -7), rightOutputs(source, 8));
  }

  @Test
  void runsInstructionThatSharesALineWithALabel() {
    assertEquals(List.of(8), rightOutputs(List.of("L: MOV 8, ACC", "MOV ACC, RIGHT"), 2));
  }

  @Test
  void wrapsToFirstInstructionWhenProgramEndsInALabel() {
    assertEquals(List.of(1, 1), rightOutputs(List.of("MOV 1, RIGHT", "END:"), 2));
  }

  @Test
  void jumpToALabelAtTheEndWrapsToFirstInstruction() {
    assertEquals(
        List.of(1, 1), rightOutputs(List.of("MOV 1, RIGHT", "JMP END", "MOV 2, RIGHT", "END:"), 3));
  }

  @Test
  void nopTakesACycleAndLeavesAccUnchanged() {
    assertEquals(List.of(3), rightOutputs(List.of("MOV 3, ACC", "NOP", "MOV ACC, RIGHT"), 3));
  }

  @Test
  void blankCommentAndLabelOnlyLinesDoNotUseACycle() {
    assertEquals(List.of(1), rightOutputs(List.of("# comment", "", "X:", "MOV 1, RIGHT"), 1));
  }

  @Test
  void jroOffsetCountsInstructionsNotLines() {
    final List<Integer> outputs =
        rightOutputs(List.of("JRO 2", "# not an instruction", "MOV 1, RIGHT", "MOV 2, RIGHT"), 2);

    assertEquals(List.of(2), outputs);
  }

  @Test
  void jroPastTheEndClampsToTheLastInstruction() {
    assertEquals(List.of(2, 2), rightOutputs(List.of("JRO 5", "MOV 1, RIGHT", "MOV 2, RIGHT"), 4));
  }

  @Test
  void jroBeforeTheStartClampsToTheFirstInstruction() {
    assertEquals(List.of(1, 1), rightOutputs(List.of("MOV 1, RIGHT", "JRO -5"), 4));
  }

  @Test
  void readsFromAnyInLeftRightUpDownOrder() {
    final Map<Direction, Port> ports = new EnumMap<>(Direction.class);
    for (final Direction direction :
        List.of(Direction.DOWN, Direction.UP, Direction.RIGHT, Direction.LEFT)) {
      Port port = new Port();
      port.write(direction.ordinal(), 0, () -> {});
      ports.put(direction, port);
    }
    final T21 node = t21(ports, "MOV ANY, NIL");

    final List<Direction> drained = new ArrayList<>();
    for (int cycle = 1; cycle <= 4; ++cycle) {
      node.step(cycle);
      ports.forEach((direction, port) -> {
        if (port.peek().isEmpty() && !drained.contains(direction)) {
          drained.add(direction);
        }
      });
    }

    assertEquals(List.of(Direction.LEFT, Direction.RIGHT, Direction.UP, Direction.DOWN), drained);
  }

  @Test
  void writeToAnyDoesNotDependOnPortMapOrder() {
    final Map<Direction, Port> ports = new LinkedHashMap<>();
    for (final Direction direction :
        List.of(Direction.DOWN, Direction.UP, Direction.RIGHT, Direction.LEFT)) {
      ports.put(direction, new Port());
    }

    final T21 node = t21(ports, "MOV 1, ANY");

    node.step(1);

    assertEquals(OptionalInt.of(1), ports.get(Direction.LEFT).peek());
  }

  @Test
  void aNodeThatOnlyJumpsIsRunningEveryCycle() {
    final T21 node = t21(Map.of(), "L: JMP L");

    for (int cycle = 0; cycle < 5; ++cycle) {
      assertEquals(NodeState.RUN, node.step(cycle), "cycle " + cycle);
    }
  }

  @Test
  void readingAnEmptyPortIsInReadStateUntilAValueArrives() {
    final Port left = new Port();
    final T21 node = t21(Map.of(Direction.LEFT, left), "MOV LEFT, ACC", "JRO LEFT");

    assertEquals(NodeState.READ, node.step(0));
    left.write(1, 0, () -> {});
    assertEquals(NodeState.RUN, node.step(1));
    assertEquals(NodeState.READ, node.step(2));
  }

  @Test
  void aNodeWithoutInstructionsIsIdle() {
    final T21 node = t21(Map.of(), "# only a comment");

    assertEquals(NodeState.IDLE, node.step(0));
  }

  @Test
  void eachStepRunsOneInstructionStartingAtTheFirstCycle() {
    final Port right = new Port();
    final T21 node = t21(Map.of(Direction.RIGHT, right), "MOV 4, ACC", "MOV ACC, RIGHT");

    assertEquals(NodeState.RUN, node.step(0));
    assertEquals(NodeState.WRITE, node.step(1));
    assertEquals(OptionalInt.of(4), right.peek());
  }

  @Test
  void aMoveIntoARegisterRunsButAMoveIntoAPortWaitsInWriteState() {
    final Port right = new Port();
    final T21 node =
        t21(Map.of(Direction.RIGHT, right), "MOV 1, ACC", "MOV 2, NIL", "MOV 3, RIGHT");

    assertEquals(NodeState.RUN, node.step(0));
    assertEquals(NodeState.RUN, node.step(1));
    assertEquals(NodeState.WRITE, node.step(2));
  }

  @Test
  void aMoveIntoAnyWaitsInWriteStateOnceItPlacesTheValue() {
    final Port down = new Port();
    final T21 node = t21(Map.of(Direction.DOWN, down), "MOV 1, ANY", "NOP");

    assertEquals(NodeState.WRITE, node.step(0));
    assertEquals(OptionalInt.of(1), down.peek());
    assertEquals(NodeState.WRITE, node.step(1));
  }

  @Test
  void aWriteIsInWriteStateFromPlacingTheValueUntilItIsPickedUp() {
    final Port right = new Port();
    final T21 node = t21(Map.of(Direction.RIGHT, right), "MOV 1, RIGHT", "NOP");

    assertEquals(NodeState.WRITE, node.step(1));
    assertEquals(NodeState.WRITE, node.step(2));
    right.read(Integer.MAX_VALUE);
    assertEquals(NodeState.RUN, node.step(3));
  }

  @Test
  public void doesNotReadValueWhenWriteIsBlocked() {
    final Port up = new Port();
    final Port down = new Port();

    final Map<Direction, Port> ports = Map.of(Direction.UP, up, Direction.DOWN, down);
    up.write(5, 0, () -> {});
    down.write(10, 0, () -> {});

    final T21 node = t21(ports, "MOV UP, DOWN");
    node.step(1);

    assertTrue(up.peek().isPresent());
    assertEquals(5, up.peek().getAsInt());
    assertTrue(down.peek().isPresent());
    assertEquals(10, down.peek().getAsInt());

    down.read(1);
    node.step(2);

    assertTrue(up.peek().isEmpty());
    assertTrue(down.peek().isPresent());
    assertEquals(5, down.peek().getAsInt());
  }
}
