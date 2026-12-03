package org.ck.tis100.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public class Level {
  private final Node[][] grid;
  private final Port[][] verticalPorts;
  private final List<Queue<Integer>> inputs;
  private final List<List<Integer>> outputs;

  private final int nodes;
  private final int loc;
  private int cycle;

  public Level(
      final NodeDefinition[][] definitions,
      final List<Queue<Integer>> inputs,
      final List<List<Integer>> outputs) {
    if (definitions.length != inputs.size() || definitions.length != outputs.size()) {
      throw new IllegalArgumentException("Inputs, Outputs and Columns have to be the same length.");
    }

    for (int column = 0; column < inputs.size(); ++column) {
      final String what = "input column %d: value".formatted(column);
      inputs.get(column).forEach(value -> Word.require(value, what));
    }

    verticalPorts = new Port[definitions.length][definitions[0].length + 1];
    for (int i = 0; i < verticalPorts.length; ++i) {
      for (int j = 0; j < verticalPorts[i].length; ++j) {
        verticalPorts[i][j] = new Port();
      }
    }

    final Port[][] horizontalPorts = new Port[definitions.length - 1][definitions[0].length];
    for (int i = 0; i < horizontalPorts.length; ++i) {
      for (int j = 0; j < horizontalPorts[i].length; ++j) {
        horizontalPorts[i][j] = new Port();
      }
    }

    final List<Program> programs = new ArrayList<>();
    grid = new Node[definitions.length][definitions[0].length];
    for (int column = 0; column < definitions.length; ++column) {
      for (int row = 0; row < definitions[column].length; ++row) {
        if (definitions[column][row].type() == NodeType.T21) {
          final Program program = parse(definitions[column][row], column, row);
          programs.add(program);
          grid[column][row] = new T21(program, ports(verticalPorts, horizontalPorts, column, row));
        }
      }
    }

    nodes = (int) programs.stream().filter(program -> program.loc() > 0).count();
    loc = programs.stream().mapToInt(Program::loc).sum();

    this.inputs = inputs;
    this.outputs = outputs;
  }

  private static Program parse(final NodeDefinition definition, final int column, final int row) {
    try {
      return ProgramParser.parse(definition.instructions());
    } catch (ProgramParseException e) {
      throw new IllegalArgumentException(
          "node (%d, %d): %s".formatted(column, row, e.getMessage()), e);
    }
  }

  private static Map<Direction, Port> ports(
      final Port[][] verticalPorts,
      final Port[][] horizontalPorts,
      final int column,
      final int row) {
    final Map<Direction, Port> ports = new EnumMap<>(Direction.class);
    ports.put(Direction.UP, verticalPorts[column][row]);
    ports.put(Direction.DOWN, verticalPorts[column][row + 1]);

    if (column > 0) {
      ports.put(Direction.LEFT, horizontalPorts[column - 1][row]);
    }

    if (column < horizontalPorts.length) {
      ports.put(Direction.RIGHT, horizontalPorts[column][row]);
    }

    return ports;
  }

  public RunResult run(final List<Integer> expectedNumberOfOutputs) {
    boolean didSomething = true;
    while (didSomething
        && !outputs.stream().map(List::size).toList().equals(expectedNumberOfOutputs)) {
      didSomething = false;

      writeInputs();

      for (final Node[] column : grid) {
        for (final Node node : column) {
          if (node != null) {
            didSomething |= node.step(cycle);
          }
        }
      }

      readOutputs(cycle);
      ++cycle;
    }

    return new RunResult(cycle, nodes, loc);
  }

  private void writeInputs() {
    for (int i = 0; i < inputs.size(); ++i) {
      final Queue<Integer> input = inputs.get(i);
      if (!input.isEmpty() && verticalPorts[i][0].write(input.peek(), 0, () -> {})) {
        input.remove();
      }
    }
  }

  private void readOutputs(int cycle) {
    for (int i = 0; i < outputs.size(); ++i) {
      final List<Integer> output = outputs.get(i);
      verticalPorts[i][verticalPorts[i].length - 1].read(cycle).ifPresent(output::add);
    }
  }

  public enum NodeType {
    T21,
    T30,
    NONE;
  }

  public record NodeDefinition(NodeType type, List<String> instructions) {}
}
