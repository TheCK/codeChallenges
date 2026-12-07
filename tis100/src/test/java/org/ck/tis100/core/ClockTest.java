package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class ClockTest {
  private static final int MAX_TICKS = 1_000;

  @Test
  void countsEveryTick() {
    final Clock clock = new Clock(List.of(t21(Map.of(), Map.of(), "L: JMP L")), List.of());

    clock.tick();
    clock.tick();
    clock.tick();

    assertEquals(3, clock.ticks());
  }

  @Test
  void aTickReportsProgressWhileANodeRunsOrAValueMoves() {
    final Port out = new Port();
    final Clock clock =
        new Clock(List.of(t21(Map.of(), Map.of(Direction.DOWN, out), "MOV 1, DOWN")), List.of(out));

    assertTrue(clock.tick(), "the node offers its value and the commit makes it readable");
    assertFalse(clock.tick(), "nobody reads the value: nothing runs and nothing moves");
    assertEquals(2, clock.ticks(), "a tick without progress still counts");
  }

  @Test
  void aChainOfNodesDeliversInTheSameTickWhicheverOrderItIsVisitedIn() {
    // input -> MOV UP, DOWN -> MOV UP, DOWN -> output, as in SimulatorTest: 8 cycles for 3 values.
    for (final UnaryOperator<List<Node>> order : orders()) {
      final Port in = new Port();
      final Port middle = new Port();
      final Port out = new Port();
      final OutputSink sink = new OutputSink(out);
      final List<Node> nodes =
          List.of(
              new InputFeed(List.of(1, 2, 3), in),
              t21(Map.of(Direction.UP, in), Map.of(Direction.DOWN, middle), "MOV UP, DOWN"),
              t21(Map.of(Direction.UP, middle), Map.of(Direction.DOWN, out), "MOV UP, DOWN"),
              sink);

      assertEquals(8, ticksUntil(new Clock(order.apply(nodes), List.of(in, middle, out)), sink, 3));
      assertEquals(List.of(1, 2, 3), sink.values());
    }
  }

  @Test
  void neighboursTradingValuesBothWaysDoNotDependOnVisitOrder() {
    final List<Integer> ticks = new ArrayList<>();
    for (final UnaryOperator<List<Node>> order : orders()) {
      final Port toRight = new Port();
      final Port toLeft = new Port();
      final Port out = new Port();
      final OutputSink sink = new OutputSink(out);
      final List<Node> nodes =
          List.of(
              t21(
                  Map.of(Direction.RIGHT, toLeft),
                  Map.of(Direction.RIGHT, toRight, Direction.DOWN, out),
                  "MOV 1, RIGHT",
                  "MOV RIGHT, DOWN"),
              t21(
                  Map.of(Direction.LEFT, toRight),
                  Map.of(Direction.LEFT, toLeft),
                  "MOV LEFT, ACC",
                  "ADD 1",
                  "MOV ACC, LEFT"),
              sink);

      ticks.add(ticksUntil(new Clock(order.apply(nodes), List.of(toRight, toLeft, out)), sink, 3));
      assertEquals(List.of(2, 2, 2), sink.values());
    }

    assertEquals(ticks.getFirst(), ticks.getLast(), "ticks in default and reversed order");
  }

  private static List<UnaryOperator<List<Node>>> orders() {
    return List.of(UnaryOperator.identity(), List::reversed);
  }

  private static T21 t21(
      final Map<Direction, Port> inbound,
      final Map<Direction, Port> outbound,
      final String... source) {
    return new T21(ProgramParser.parse(List.of(source)), inbound, outbound);
  }

  private static int ticksUntil(final Clock clock, final OutputSink sink, final int count) {
    while (sink.values().size() < count && clock.ticks() < MAX_TICKS) {
      clock.tick();
    }
    return clock.ticks();
  }
}
