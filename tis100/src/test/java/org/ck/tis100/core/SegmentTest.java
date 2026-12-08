package org.ck.tis100.core;

import static org.ck.tis100.core.Puzzle.Cell.T21;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SegmentTest {

  private static final Puzzle PUZZLE =
      new Puzzle(List.of(List.of(T21), List.of(T21)), List.of(0), List.of(0));

  private static final class TwoSolutions extends Segment {
    TwoSolutions() {
      super(
          PUZZLE,
          Map.of(new Position(0, 0), "MOV UP, DOWN", new Position(1, 0), "MOV UP, DOWN"),
          Map.of(new Position(0, 0), "MOV UP, ACC\nMOV ACC, DOWN"));
    }
  }

  private static final class OneSolution extends Segment {
    OneSolution(final Map<Position, String> sources) {
      super(PUZZLE, sources);
    }
  }

  @Test
  void aSegmentGivenOneSetOfSourcesHasOneSolutionForBothRecords() {
    final Segment segment =
        new OneSolution(Map.of(new Position(0, 0), "MOV UP, ACC\nMOV ACC, DOWN"));

    for (final Solution solution : List.of(segment.fewestCycles(), segment.fewestNodesAndLines())) {
      assertEquals(1, solution.nodes());
      assertEquals(2, solution.loc());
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
  void eachRecordGetsTheSolutionWrittenForIt() {
    final Segment segment = new TwoSolutions();

    assertEquals(2, segment.fewestCycles().nodes());
    assertEquals(1, segment.fewestNodesAndLines().nodes());
  }
}
