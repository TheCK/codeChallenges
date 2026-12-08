package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

final class T21Bench {
  private static final int MAX_CYCLES = 10_000;

  private final Slot outgoing = new Slot();
  private final Map<Direction, Slot> neighbours = new EnumMap<>(Direction.class);

  private final List<Node> inputs = new ArrayList<>();
  private final Map<Direction, OutputSink> outputs = new LinkedHashMap<>();

  T21Bench input(final Direction direction, final Integer... values) {
    final Slot slot = new Slot();
    neighbours.put(direction, slot);
    inputs.add(new InputFeed(List.of(values), slot, direction.opposite()));
    return this;
  }

  T21Bench output(final Direction direction) {
    outputs.put(direction, new OutputSink(outgoing, direction.opposite()));
    return this;
  }

  Running program(final String... source) {
    return new Running(new T21(ProgramParser.parse(List.of(source)), outgoing, neighbours));
  }

  final class Running {
    private final RecordingNode node;
    private final Clock clock;

    private Running(final T21 t21) {
      node = new RecordingNode(t21);
      final List<Node> nodes = new ArrayList<>(inputs);
      nodes.add(node);
      nodes.addAll(outputs.values());
      clock = new Clock(nodes);
    }

    NodeState cycle() {
      clock.tick();
      return node.state;
    }

    List<Integer> outputs(final Direction direction) {
      return outputs.get(direction).values();
    }

    List<Integer> runUntilOutputs(final Direction direction, final int count) {
      runUntil(() -> outputs(direction).size() >= count);
      return outputs(direction);
    }

    void runUntil(final BooleanSupplier done) {
      while (!done.getAsBoolean() && clock.ticks() < MAX_CYCLES) {
        cycle();
      }
    }

    int cyclesUntilOutputs(final Direction direction, final int count) {
      assertEquals(count, runUntilOutputs(direction, count).size(), "outputs received");
      return clock.ticks();
    }
  }

  private static final class RecordingNode implements Node {
    private final Node node;
    private NodeState state;

    RecordingNode(final Node node) {
      this.node = node;
    }

    @Override
    public NodeState step() {
      return state = node.step();
    }

    @Override
    public boolean commit() {
      return node.commit();
    }
  }
}
