package org.ck.tis100.core;

import static org.ck.tis100.core.Puzzle.Cell.DAMAGED;
import static org.ck.tis100.core.Puzzle.Cell.T21;
import static org.ck.tis100.core.Puzzle.Cell.T30;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SimulatorTest {

  private static final List<Integer> VALUES = List.of(1, 2, 3);

  @Test
  void rowsAreStackedTopToBottom() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21), List.of(T21)), List.of(0), List.of(0));
    final Solution solution =
        new Solution(
            puzzle, Map.of(new Position(0, 0), "MOV UP, DOWN", new Position(1, 0), "MOV UP, DOWN"));

    final RunResult result = Simulator.run(solution, List.of(VALUES), List.of(3));

    assertEquals(List.of(VALUES), result.outputs());
    assertEquals(2, result.score().nodes());
    assertEquals(2, result.score().loc());
  }

  @Test
  void neighboursInARowTalkThroughLeftAndRight() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21, T21)), List.of(0), List.of(1));
    final Solution solution =
        new Solution(
            puzzle,
            Map.of(new Position(0, 0), "MOV UP, RIGHT", new Position(0, 1), "MOV LEFT, DOWN"));

    final RunResult result = Simulator.run(solution, List.of(VALUES), List.of(3));

    assertEquals(List.of(VALUES), result.outputs());
  }

  @Test
  void inputsAndOutputsFollowThePuzzlesOrderNotTheColumnOrder() {
    final Puzzle puzzle =
        new Puzzle(List.of(List.of(T21, T21), List.of(T21, T21)), List.of(1, 0), List.of(0, 1));
    final String passThrough = "MOV UP, DOWN";
    final Solution solution =
        new Solution(
            puzzle,
            Map.of(
                new Position(0, 0), passThrough,
                new Position(0, 1), passThrough,
                new Position(1, 0), passThrough,
                new Position(1, 1), passThrough));

    final RunResult result =
        Simulator.run(solution, List.of(List.of(1, 2), List.of(7, 8, 9)), List.of(3, 2));

    assertEquals(List.of(List.of(7, 8, 9), List.of(1, 2)), result.outputs());
  }

  @Test
  void aNodeHasNoPortTowardsADamagedCellSoAnAnyWriteGoesToARealNeighbour() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(DAMAGED, T21, T21)), List.of(), List.of(2));
    final Solution solution =
        new Solution(
            puzzle, Map.of(new Position(0, 1), "MOV 5, ANY", new Position(0, 2), "MOV LEFT, DOWN"));

    final RunResult result = Simulator.run(solution, List.of(), List.of(1));

    assertEquals(List.of(List.of(5)), result.outputs());
  }

  @Test
  void inputValuesOutsideTheWordRangeAreRejectedNamingTheirInput() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21, T21)), List.of(0, 1), List.of(0));
    final Solution solution = new Solution(puzzle, Map.of());

    final IllegalArgumentException e =
        assertThrows(
            IllegalArgumentException.class,
            () -> Simulator.run(solution, List.of(List.of(5), List.of(999, 1000)), List.of(0)));

    assertTrue(e.getMessage().contains("1000"), e.getMessage());
    assertTrue(e.getMessage().contains("input 1"), e.getMessage());
  }

  @Test
  void runRejectsInputsAndOutputCountsThatDoNotMatchThePuzzle() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21)), List.of(0), List.of(0));
    final Solution solution = new Solution(puzzle, Map.of());

    assertThrows(
        IllegalArgumentException.class,
        () -> Simulator.run(solution, List.of(List.of(1), List.of(2)), List.of(0)));
    assertThrows(
        IllegalArgumentException.class,
        () -> Simulator.run(solution, List.of(List.of(1)), List.of(0, 0)));
  }

  @Test
  void nodesWithoutInstructionsDoNotCountAsUsedNodes() {
    final Puzzle puzzle =
        new Puzzle(List.of(List.of(T21, T21), List.of(T21, T21)), List.of(0), List.of(0));
    final Solution solution =
        new Solution(
            puzzle,
            Map.of(
                new Position(0, 0), "MOV UP, DOWN",
                new Position(0, 1), "# only a comment\nIDLE:",
                new Position(1, 0), "MOV UP, DOWN"));

    final Score score = Simulator.run(solution, List.of(VALUES), List.of(3)).score();

    assertEquals(2, score.nodes());
    assertEquals(2, score.loc());
  }

  @Test
  void stackMemoryNodesAreRejectedWhenRun() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21, T30)), List.of(0), List.of(0));
    final Solution solution = new Solution(puzzle, Map.of(new Position(0, 0), "MOV UP, DOWN"));

    assertThrows(
        UnsupportedOperationException.class,
        () -> Simulator.run(solution, List.of(List.of()), List.of(0)));
  }
}
