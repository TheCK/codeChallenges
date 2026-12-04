package org.ck.tis100.core;

import static org.ck.tis100.core.Puzzle.Cell.T21;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SegmentTest {

  private static final Puzzle PUZZLE =
      new Puzzle(List.of(List.of(T21), List.of(T21)), List.of(0), List.of(0));

  private static final class TwoSolutions extends Segment {
    TwoSolutions() {
      super(
          PUZZLE,
          goal ->
              switch (goal) {
                case CYCLES ->
                    Map.of(new Position(0, 0), "MOV UP, DOWN", new Position(1, 0), "MOV UP, DOWN");
                case NODES, LINES -> Map.of(new Position(0, 0), "MOV UP, ACC\nMOV ACC, DOWN");
              });
    }
  }

  private static final class OneSolution extends Segment {
    OneSolution(final Map<Position, String> sources) {
      super(PUZZLE, sources);
    }
  }

  @Test
  void aSegmentGivenOneSetOfSourcesUsesItForEveryGoal() {
    final Segment segment =
        new OneSolution(Map.of(new Position(0, 0), "MOV UP, ACC\nMOV ACC, DOWN"));

    for (final Goal goal : Goal.values()) {
      final Solution solution = segment.solutionFor(goal);
      assertEquals(1, solution.nodes(), goal.name());
      assertEquals(2, solution.loc(), goal.name());
    }
  }

  @Test
  void aSourceThatDoesNotParseIsRejectedWhenTheSegmentIsCreated() {
    final Map<Position, String> sources = Map.of(new Position(1, 0), "MOVE UP, DOWN");

    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> new OneSolution(sources));

    assertTrue(e.getMessage().contains("row 1, column 0"), e.getMessage());
  }

  @Test
  void goalsSharingTheirSourcesShareOneSolution() {
    final Segment segment = new TwoSolutions();

    final Map<Set<Goal>, Solution> solutions = segment.solutions();

    assertEquals(Set.of(Set.of(Goal.CYCLES), Set.of(Goal.NODES, Goal.LINES)), solutions.keySet());
    assertEquals(2, solutions.get(Set.of(Goal.CYCLES)).nodes());
    assertEquals(1, solutions.get(Set.of(Goal.NODES, Goal.LINES)).nodes());
  }

  @Test
  void eachGoalGetsTheSolutionWrittenForIt() {
    final Segment segment = new TwoSolutions();

    assertEquals(2, segment.solutionFor(Goal.CYCLES).nodes());
    assertEquals(1, segment.solutionFor(Goal.NODES).nodes());
  }
}
