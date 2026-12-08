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
    final Clock clock = new Clock(List.of(t21(new Slot(), Map.of(), "L: JMP L")));

    clock.tick();
    clock.tick();
    clock.tick();

    assertEquals(3, clock.ticks());
  }

  @Test
  void aTickReportsProgressWhileANodeRunsOrAValueMoves() {
    final Slot out = new Slot();
    final Clock clock = new Clock(List.of(t21(out, Map.of(), "MOV 1, DOWN")));

    assertTrue(clock.tick(), "the node offers its value and the commit makes it readable");
    assertFalse(clock.tick(), "nobody reads the value: nothing runs and nothing moves");
    assertEquals(2, clock.ticks(), "a tick without progress still counts");
  }

  @Test
  void aChainOfNodesDeliversInTheSameTickWhicheverOrderItIsVisitedIn() {
    for (final UnaryOperator<List<Node>> order : orders()) {
      final Slot in = new Slot();
      final Slot upper = new Slot();
      final Slot lower = new Slot();
      final OutputSink sink = new OutputSink(lower, Direction.UP);
      final List<Node> nodes =
          List.of(
              new InputFeed(List.of(1, 2, 3), in, Direction.DOWN),
              t21(upper, Map.of(Direction.UP, in, Direction.DOWN, lower), "MOV UP, DOWN"),
              t21(lower, Map.of(Direction.UP, upper), "MOV UP, DOWN"),
              sink);

      assertEquals(8, ticksUntil(new Clock(order.apply(nodes)), sink, 3));
      assertEquals(List.of(1, 2, 3), sink.values());
    }
  }

  @Test
  void neighboursTradingValuesBothWaysDoNotDependOnVisitOrder() {
    final List<Integer> ticks = new ArrayList<>();
    for (final UnaryOperator<List<Node>> order : orders()) {
      final Slot left = new Slot();
      final Slot right = new Slot();
      final OutputSink sink = new OutputSink(left, Direction.UP);
      final List<Node> nodes =
          List.of(
              t21(left, Map.of(Direction.RIGHT, right), "MOV 1, RIGHT", "MOV RIGHT, DOWN"),
              t21(right, Map.of(Direction.LEFT, left), "MOV LEFT, ACC", "ADD 1", "MOV ACC, LEFT"),
              sink);

      ticks.add(ticksUntil(new Clock(order.apply(nodes)), sink, 3));
      assertEquals(List.of(2, 2, 2), sink.values());
    }

    assertEquals(ticks.getFirst(), ticks.getLast(), "ticks in default and reversed order");
  }

  private static List<UnaryOperator<List<Node>>> orders() {
    return List.of(UnaryOperator.identity(), List::reversed);
  }

  private static T21 t21(
      final Slot outgoing, final Map<Direction, Slot> neighbours, final String... source) {
    return new T21(ProgramParser.parse(List.of(source)), outgoing, neighbours);
  }

  private static int ticksUntil(final Clock clock, final OutputSink sink, final int count) {
    while (sink.values().size() < count && clock.ticks() < MAX_TICKS) {
      clock.tick();
    }
    return clock.ticks();
  }
}
