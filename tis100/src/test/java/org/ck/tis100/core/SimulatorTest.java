package org.ck.tis100.core;

import static org.ck.tis100.core.Puzzle.Cell.DAMAGED;
import static org.ck.tis100.core.Puzzle.Cell.T21;
import static org.ck.tis100.core.Puzzle.Cell.T30;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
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

    final RunResult.Completed result =
        assertInstanceOf(
            RunResult.Completed.class, Simulator.run(solution, List.of(VALUES), List.of(3)));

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
  void aWriteToAnyReachesTheOutputBelow() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21)), List.of(0), List.of(0));
    final Solution solution = new Solution(puzzle, Map.of(new Position(0, 0), "MOV UP, ANY"));

    final RunResult result = Simulator.run(solution, List.of(VALUES), List.of(3));

    assertEquals(List.of(VALUES), result.outputs());
  }

  @Test
  void anAnyWriteNextToADamagedCellGoesToARealNeighbour() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(DAMAGED, T21, T21)), List.of(), List.of(2));
    final Solution solution =
        new Solution(
            puzzle, Map.of(new Position(0, 1), "MOV 5, ANY", new Position(0, 2), "MOV LEFT, DOWN"));

    final RunResult result = Simulator.run(solution, List.of(), List.of(1));

    assertEquals(List.of(List.of(5)), result.outputs());
  }

  @Test
  void ofTwoNeighboursReadingTheSameAnyWriteTheUpperThenTheLeftOneGetsIt() {
    final Puzzle puzzle =
        new Puzzle(List.of(List.of(T21, T21), List.of(T21, T21)), List.of(), List.of(0));
    final Solution solution =
        new Solution(
            puzzle,
            Map.of(
                new Position(0, 1), "MOV DOWN, ACC\nHALT: JMP HALT",
                new Position(1, 0), "MOV RIGHT, DOWN",
                new Position(1, 1), "MOV 1, ANY\nMOV 2, ANY"));

    final RunResult result = Simulator.run(solution, List.of(), List.of(1));

    assertEquals(List.of(List.of(2)), result.outputs());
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

    final Score score =
        assertInstanceOf(
                RunResult.Completed.class, Simulator.run(solution, List.of(VALUES), List.of(3)))
            .score();

    assertEquals(2, score.nodes());
    assertEquals(2, score.loc());
  }

  @Test
  void twoNodesReadingFromEachOtherEndInDeadlock() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21, T21)), List.of(), List.of(0));
    final Solution solution =
        new Solution(
            puzzle,
            Map.of(new Position(0, 0), "MOV RIGHT, DOWN", new Position(0, 1), "MOV LEFT, ACC"));

    final RunResult result = Simulator.run(solution, List.of(), List.of(1));

    assertEquals(
        RunResult.Failed.Reason.DEADLOCK,
        assertInstanceOf(RunResult.Failed.class, result).reason());
  }

  @Test
  void twoNodesWritingToEachOtherEndInDeadlock() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21, T21)), List.of(), List.of(0));
    final Solution solution =
        new Solution(
            puzzle, Map.of(new Position(0, 0), "MOV 1, RIGHT", new Position(0, 1), "MOV 2, LEFT"));

    final RunResult result = Simulator.run(solution, List.of(), List.of(1));

    assertEquals(
        RunResult.Failed.Reason.DEADLOCK,
        assertInstanceOf(RunResult.Failed.class, result).reason());
  }

  @Test
  void aWriteTowardsTheGridEdgeEndsInDeadlock() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21)), List.of(), List.of(0));
    final Solution solution = new Solution(puzzle, Map.of(new Position(0, 0), "MOV 1, LEFT"));

    final RunResult result = Simulator.run(solution, List.of(), List.of(1));

    // Cycle 1 offers the value like any write; cycle 2 is the first in which nothing happens.
    assertEquals(
        new RunResult.Failed(RunResult.Failed.Reason.DEADLOCK, 2, List.of(List.of())), result);
  }

  @Test
  void aSolutionThatNeverProducesItsOutputsTimesOutAtTheCycleLimit() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21)), List.of(), List.of(0));
    final Solution solution = new Solution(puzzle, Map.of(new Position(0, 0), "ADD 1"));

    final RunResult result =
        assertTimeoutPreemptively(
            Duration.ofSeconds(5), () -> Simulator.run(solution, List.of(), List.of(1), 500));

    assertEquals(
        new RunResult.Failed(RunResult.Failed.Reason.TIMEOUT, 500, List.of(List.of())), result);
  }

  @Test
  void valuesMovingOnlyThroughInputsAndOutputsCountAsProgress() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21)), List.of(0), List.of(0));
    final Solution solution = new Solution(puzzle, Map.of(new Position(0, 0), "MOV UP, DOWN"));

    final RunResult result = Simulator.run(solution, List.of(VALUES), List.of(3));

    assertInstanceOf(RunResult.Completed.class, result);
    assertEquals(List.of(VALUES), result.outputs());
  }

  @Test
  void aNodeThatOnlyJumpsIsRunningNotDeadlocked() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21)), List.of(), List.of(0));
    final Solution solution = new Solution(puzzle, Map.of(new Position(0, 0), "L: JMP L"));

    final RunResult result = Simulator.run(solution, List.of(), List.of(1), 500);

    assertEquals(
        new RunResult.Failed(RunResult.Failed.Reason.TIMEOUT, 500, List.of(List.of())), result);
  }

  @Test
  void inputsAndOutputsMoveValuesWithTheSameTimingAsNeighbours() {
    final Puzzle puzzle = new Puzzle(List.of(List.of(T21)), List.of(0), List.of(0));
    final Solution solution = new Solution(puzzle, Map.of(new Position(0, 0), "MOV UP, DOWN"));

    final RunResult result = Simulator.run(solution, List.of(VALUES), List.of(3));

    assertEquals(7, assertInstanceOf(RunResult.Completed.class, result).score().cycles());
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
