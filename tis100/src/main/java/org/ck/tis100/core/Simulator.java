package org.ck.tis100.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Simulator {
  public static final int DEFAULT_CYCLE_LIMIT = 100_000;

  private final Solution solution;
  private final List<OutputSink> outputs;
  private final Clock clock;

  public static RunResult run(
      final Solution solution,
      final List<List<Integer>> inputs,
      final List<Integer> expectedOutputCounts) {
    return run(solution, inputs, expectedOutputCounts, DEFAULT_CYCLE_LIMIT);
  }

  public static RunResult run(
      final Solution solution,
      final List<List<Integer>> inputs,
      final List<Integer> expectedOutputCounts,
      final int cycleLimit) {
    validate(solution.puzzle(), inputs, expectedOutputCounts, cycleLimit);

    return new Simulator(solution, inputs).runUntil(expectedOutputCounts, cycleLimit);
  }

  private static void validate(
      final Puzzle puzzle,
      final List<List<Integer>> inputs,
      final List<Integer> expectedOutputCounts,
      final int cycleLimit) {
    if (cycleLimit <= 0) {
      throw new IllegalArgumentException("the cycle limit must be positive, got " + cycleLimit);
    }

    if (inputs.size() != puzzle.inputColumns().size()) {
      throw new IllegalArgumentException(
          "the puzzle has %d inputs, got %d"
              .formatted(puzzle.inputColumns().size(), inputs.size()));
    }

    if (expectedOutputCounts.size() != puzzle.outputColumns().size()) {
      throw new IllegalArgumentException(
          "the puzzle has %d outputs, got %d expected counts"
              .formatted(puzzle.outputColumns().size(), expectedOutputCounts.size()));
    }

    for (int i = 0; i < inputs.size(); ++i) {
      final String what = "input %d: value".formatted(i);
      inputs.get(i).forEach(value -> Word.require(value, what));
    }
  }

  private Simulator(final Solution solution, final List<List<Integer>> inputs) {
    this.solution = solution;
    final Puzzle puzzle = solution.puzzle();
    final Wiring wiring = new Wiring(puzzle);
    final List<Node> nodes = new ArrayList<>();

    final List<Position> inputPositions = puzzle.inputs();
    for (int i = 0; i < inputs.size(); ++i) {
      nodes.add(new InputFeed(inputs.get(i), wiring.slot(inputPositions.get(i)), Direction.DOWN));
    }

    for (final Position position : puzzle.nodes()) {
      nodes.add(
          switch (puzzle.cell(position)) {
            case T21 ->
                new T21(
                    solution.program(position), wiring.slot(position), wiring.neighbours(position));
            case T30 ->
                throw new UnsupportedOperationException(
                    "T30 stack memory nodes are not supported yet");
            case DAMAGED -> throw new AssertionError("nodes() skips damaged cells");
          });
    }

    outputs =
        puzzle.outputs().stream()
            .map(
                output -> new OutputSink(wiring.slot(output.neighbour(Direction.UP)), Direction.UP))
            .toList();
    nodes.addAll(outputs);
    clock = new Clock(nodes);
  }

  private RunResult runUntil(final List<Integer> expectedOutputCounts, final int cycleLimit) {
    while (!outputCounts().equals(expectedOutputCounts)) {
      if (clock.ticks() >= cycleLimit) {
        return failed(RunResult.Failed.Reason.TIMEOUT);
      }
      if (!clock.tick()) {
        return failed(RunResult.Failed.Reason.DEADLOCK);
      }
    }

    return new RunResult.Completed(
        new Score(clock.ticks(), solution.nodes(), solution.loc()), outputValues());
  }

  private RunResult failed(final RunResult.Failed.Reason reason) {
    return new RunResult.Failed(reason, clock.ticks(), outputValues());
  }

  private List<Integer> outputCounts() {
    return outputs.stream().map(output -> output.values().size()).toList();
  }

  private List<List<Integer>> outputValues() {
    return outputs.stream().map(OutputSink::values).toList();
  }

  private static final class Wiring {
    private final Map<Position, Slot> slots = new HashMap<>();

    Wiring(final Puzzle puzzle) {
      puzzle.inputs().forEach(input -> slots.put(input, new Slot()));
      puzzle.nodes().forEach(node -> slots.put(node, new Slot()));
    }

    Slot slot(final Position position) {
      return Objects.requireNonNull(slots.get(position), () -> "nothing writes at " + position);
    }

    Map<Direction, Slot> neighbours(final Position position) {
      final Map<Direction, Slot> neighbours = new EnumMap<>(Direction.class);
      for (final Direction direction : Direction.values()) {
        final Slot slot = slots.get(position.neighbour(direction));
        if (slot != null) {
          neighbours.put(direction, slot);
        }
      }
      return neighbours;
    }
  }
}
