package org.ck.tis100.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class Simulator {
  private final List<Node> nodes = new ArrayList<>();
  private final List<Port> inputPorts;
  private final List<Port> outputPorts;
  private final List<Queue<Integer>> pending;
  private final List<List<Integer>> outputs;
  private int cycle;

  public static RunResult run(
      final Solution solution,
      final List<List<Integer>> inputs,
      final List<Integer> expectedOutputCounts) {
    validate(solution.puzzle(), inputs, expectedOutputCounts);

    final Simulator simulator = new Simulator(solution, inputs);
    final int cycles = simulator.runUntil(expectedOutputCounts);

    return new RunResult(new Score(cycles, solution.nodes(), solution.loc()), simulator.outputs);
  }

  private static void validate(
      final Puzzle puzzle,
      final List<List<Integer>> inputs,
      final List<Integer> expectedOutputCounts) {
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
    final Puzzle puzzle = solution.puzzle();
    final Wiring wiring = new Wiring(puzzle);

    for (int column = 0; column < puzzle.columns(); ++column) {
      for (int row = 0; row < puzzle.rows(); ++row) {
        final Position position = new Position(row, column);
        switch (puzzle.cell(position)) {
          case T21 -> nodes.add(new T21(solution.program(position), wiring.portsOf(position)));
          case T30 ->
              throw new UnsupportedOperationException(
                  "T30 stack memory nodes are not supported yet");
          case DAMAGED -> {}
        }
      }
    }

    inputPorts = wiring.ioPorts(puzzle.inputs(), Direction.DOWN);
    outputPorts = wiring.ioPorts(puzzle.outputs(), Direction.UP);
    pending = inputs.stream().<Queue<Integer>>map(ArrayDeque::new).toList();
    outputs = outputPorts.stream().<List<Integer>>map(_ -> new ArrayList<>()).toList();
  }

  private int runUntil(final List<Integer> expectedOutputCounts) {
    boolean didSomething = true;
    while (didSomething && !outputCounts().equals(expectedOutputCounts)) {
      didSomething = tick();
    }

    return cycle;
  }

  private boolean tick() {
    writeInputs();

    boolean didSomething = false;
    for (final Node node : nodes) {
      didSomething |= node.step(cycle);
    }

    readOutputs();
    ++cycle;

    return didSomething;
  }

  private List<Integer> outputCounts() {
    return outputs.stream().map(List::size).toList();
  }

  private void writeInputs() {
    for (int i = 0; i < pending.size(); ++i) {
      final Queue<Integer> input = pending.get(i);
      if (!input.isEmpty() && inputPorts.get(i).write(input.peek(), 0, () -> {})) {
        input.remove();
      }
    }
  }

  private void readOutputs() {
    for (int i = 0; i < outputs.size(); ++i) {
      outputPorts.get(i).read(cycle).ifPresent(outputs.get(i)::add);
    }
  }

  private static final class Wiring {
    private final Set<Position> endpoints;
    private final Map<Set<Position>, Port> links = new HashMap<>();

    Wiring(final Puzzle puzzle) {
      endpoints = puzzle.endpoints();
    }

    Map<Direction, Port> portsOf(final Position position) {
      final Map<Direction, Port> ports = new EnumMap<>(Direction.class);
      for (final Direction direction : Direction.values()) {
        final Position neighbour = position.neighbour(direction);
        if (endpoints.contains(neighbour)) {
          ports.put(direction, link(position, neighbour));
        }
      }
      return ports;
    }

    List<Port> ioPorts(final List<Position> ios, final Direction gridSide) {
      return ios.stream().map(io -> link(io, io.neighbour(gridSide))).toList();
    }

    private Port link(final Position a, final Position b) {
      return links.computeIfAbsent(Set.of(a, b), _ -> new Port());
    }
  }
}
