package org.ck.tis100.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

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

    final List<Port> inputPorts = wiring.inputPorts(puzzle.inputs());
    for (int i = 0; i < inputs.size(); ++i) {
      nodes.add(new InputFeed(inputs.get(i), inputPorts.get(i)));
    }

    for (int column = 0; column < puzzle.columns(); ++column) {
      for (int row = 0; row < puzzle.rows(); ++row) {
        final Position position = new Position(row, column);
        switch (puzzle.cell(position)) {
          case T21 ->
              nodes.add(
                  new T21(
                      solution.program(position),
                      wiring.inbound(position),
                      wiring.outbound(position)));
          case T30 ->
              throw new UnsupportedOperationException(
                  "T30 stack memory nodes are not supported yet");
          case DAMAGED -> {}
        }
      }
    }

    outputs = wiring.outputPorts(puzzle.outputs()).stream().map(OutputSink::new).toList();
    nodes.addAll(outputs);
    clock = new Clock(nodes, wiring.ports());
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
    private record Link(Position from, Position to) {}

    private final Map<Link, Port> links = new HashMap<>();

    Wiring(final Puzzle puzzle) {
      final Set<Position> endpoints = puzzle.endpoints();
      for (final Position from : endpoints) {
        for (final Direction direction : Direction.values()) {
          final Position to = from.neighbour(direction);
          if (endpoints.contains(to)) {
            links.put(new Link(from, to), new Port());
          }
        }
      }
    }

    Collection<Port> ports() {
      return links.values();
    }

    Map<Direction, Port> inbound(final Position position) {
      return byDirection(position, neighbour -> new Link(neighbour, position));
    }

    Map<Direction, Port> outbound(final Position position) {
      return byDirection(position, neighbour -> new Link(position, neighbour));
    }

    List<Port> inputPorts(final List<Position> inputs) {
      return inputs.stream().map(input -> link(input, input.neighbour(Direction.DOWN))).toList();
    }

    List<Port> outputPorts(final List<Position> outputs) {
      return outputs.stream().map(output -> link(output.neighbour(Direction.UP), output)).toList();
    }

    private Map<Direction, Port> byDirection(
        final Position position, final Function<Position, Link> linkTo) {
      final Map<Direction, Port> ports = new EnumMap<>(Direction.class);
      for (final Direction direction : Direction.values()) {
        final Port port = links.get(linkTo.apply(position.neighbour(direction)));
        if (port != null) {
          ports.put(direction, port);
        }
      }
      return ports;
    }

    private Port link(final Position from, final Position to) {
      return Objects.requireNonNull(
          links.get(new Link(from, to)), () -> "no link from " + from + " to " + to);
    }
  }
}
