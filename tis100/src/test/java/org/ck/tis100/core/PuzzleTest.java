package org.ck.tis100.core;

import static org.ck.tis100.core.Puzzle.Cell.DAMAGED;
import static org.ck.tis100.core.Puzzle.Cell.T21;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class PuzzleTest {

  private static final List<List<Puzzle.Cell>> CELLS =
      List.of(List.of(T21, DAMAGED), List.of(DAMAGED, T21));

  @Test
  void inputsSitAboveTheTopRowAndOutputsBelowTheBottomRowInPuzzleOrder() {
    final Puzzle puzzle =
        new Puzzle(
            List.of(List.of(T21, T21, T21), List.of(T21, T21, T21)), List.of(2, 0), List.of(1));

    assertEquals(List.of(new Position(-1, 2), new Position(-1, 0)), puzzle.inputs());
    assertEquals(List.of(new Position(2, 1)), puzzle.outputs());
  }

  @Test
  void nodesAreListedRowByRowFromLeftToRightSkippingDamagedCells() {
    final Puzzle puzzle =
        new Puzzle(
            List.of(List.of(T21, DAMAGED, T21), List.of(T21, T21, DAMAGED)), List.of(), List.of());

    assertEquals(
        List.of(new Position(0, 0), new Position(0, 2), new Position(1, 0), new Position(1, 1)),
        puzzle.nodes());
  }

  @Test
  void anInputAboveADamagedCellIsRejectedNamingItsColumn() {
    final IllegalArgumentException e =
        assertThrows(
            IllegalArgumentException.class, () -> new Puzzle(CELLS, List.of(1), List.of(1)));

    assertTrue(e.getMessage().contains("column 1"), e.getMessage());
  }

  @Test
  void anOutputBelowADamagedCellIsRejectedNamingItsColumn() {
    final IllegalArgumentException e =
        assertThrows(
            IllegalArgumentException.class, () -> new Puzzle(CELLS, List.of(0), List.of(0)));

    assertTrue(e.getMessage().contains("column 0"), e.getMessage());
  }

  @Test
  void twoInputsOnTheSameColumnAreRejectedNamingItsColumn() {
    final List<List<Puzzle.Cell>> cells = List.of(List.of(T21, T21));

    final IllegalArgumentException e =
        assertThrows(
            IllegalArgumentException.class, () -> new Puzzle(cells, List.of(1, 0, 1), List.of(0)));

    assertTrue(e.getMessage().contains("input column 1"), e.getMessage());
  }

  @Test
  void twoOutputsOnTheSameColumnAreRejectedNamingItsColumn() {
    final List<List<Puzzle.Cell>> cells = List.of(List.of(T21, T21));

    final IllegalArgumentException e =
        assertThrows(
            IllegalArgumentException.class, () -> new Puzzle(cells, List.of(0), List.of(0, 0)));

    assertTrue(e.getMessage().contains("output column 0"), e.getMessage());
  }

  @Test
  void anIoColumnOutsideTheGridIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> new Puzzle(CELLS, List.of(2), List.of(1)));
    assertThrows(IllegalArgumentException.class, () -> new Puzzle(CELLS, List.of(0), List.of(-1)));
  }
}
