package org.ck.tis100.core;

import static org.ck.tis100.core.Puzzle.Cell.DAMAGED;
import static org.ck.tis100.core.Puzzle.Cell.T21;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SolutionTest {

  private static final Puzzle PUZZLE =
      new Puzzle(List.of(List.of(T21, DAMAGED), List.of(T21, T21)), List.of(0), List.of(1));

  @Test
  void cellsLeftOutHoldAnEmptyProgram() {
    final Solution solution = new Solution(PUZZLE, Map.of(new Position(1, 1), "MOV UP, DOWN"));

    assertEquals(0, solution.program(new Position(0, 0)).loc());
    assertEquals(0, solution.program(new Position(1, 0)).loc());
    assertEquals(1, solution.program(new Position(1, 1)).loc());
    assertEquals(1, solution.nodes());
  }

  @Test
  void nodesCountOnlyCellsWithInstructionsAndLocCountsTheirInstructions() {
    final Solution solution =
        new Solution(
            PUZZLE,
            Map.of(
                new Position(0, 0), "START:\nMOV UP, ACC\nADD ACC\nMOV ACC, DOWN\nJMP START",
                new Position(1, 0), "# only a comment\nIDLE:",
                new Position(1, 1), "MOV UP, DOWN"));

    assertEquals(2, solution.nodes());
    assertEquals(5, solution.loc());
  }

  @Test
  void aProgramOnADamagedCellIsRejectedNamingTheCell() {
    final Map<Position, String> sources = Map.of(new Position(0, 1), "MOV UP, DOWN");

    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> new Solution(PUZZLE, sources));

    assertTrue(e.getMessage().contains("row 0, column 1"), e.getMessage());
  }

  @Test
  void aProgramOutsideTheGridIsRejectedNamingItsPosition() {
    final Map<Position, String> sources = Map.of(new Position(2, 0), "MOV UP, DOWN");

    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> new Solution(PUZZLE, sources));

    assertTrue(e.getMessage().contains("row 2, column 0"), e.getMessage());
  }

  @Test
  void parseErrorsNameTheCellTheyCameFrom() {
    final Map<Position, String> sources =
        Map.of(new Position(0, 0), "MOV UP, DOWN", new Position(1, 1), "NEG\nMOVE UP, DOWN");

    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> new Solution(PUZZLE, sources));

    assertTrue(e.getMessage().contains("row 1, column 1"), e.getMessage());
    assertTrue(e.getMessage().contains("line 2"), e.getMessage());
    final ProgramParseException cause = assertInstanceOf(ProgramParseException.class, e.getCause());
    assertEquals(2, cause.line());
  }
}
