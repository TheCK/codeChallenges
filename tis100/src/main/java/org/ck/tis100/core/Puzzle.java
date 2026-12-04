package org.ck.tis100.core;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record Puzzle(
    List<List<Cell>> cells, List<Integer> inputColumns, List<Integer> outputColumns) {
  public Puzzle {
    cells = cells.stream().map(List::copyOf).toList();
    inputColumns = List.copyOf(inputColumns);
    outputColumns = List.copyOf(outputColumns);

    if (cells.isEmpty() || cells.getFirst().isEmpty()) {
      throw new IllegalArgumentException("a puzzle needs at least one cell");
    }

    final int columns = cells.getFirst().size();
    if (cells.stream().anyMatch(row -> row.size() != columns)) {
      throw new IllegalArgumentException("every row needs %d cells".formatted(columns));
    }

    requireAttachable(inputColumns, cells.getFirst(), "input");
    requireAttachable(outputColumns, cells.getLast(), "output");
  }

  private static void requireAttachable(
      final List<Integer> columns, final List<Cell> edgeRow, final String what) {
    final Set<Integer> seen = new HashSet<>();

    for (final int column : columns) {
      if (!seen.add(column)) {
        throw new IllegalArgumentException(
            "%s column %d is attached more than once".formatted(what, column));
      }

      if (column < 0 || column >= edgeRow.size()) {
        throw new IllegalArgumentException(
            "%s column %d is outside the grid of %d columns"
                .formatted(what, column, edgeRow.size()));
      }

      if (!edgeRow.get(column).isNode()) {
        throw new IllegalArgumentException(
            "%s column %d attaches to a damaged cell".formatted(what, column));
      }
    }
  }

  public int rows() {
    return cells.size();
  }

  public int columns() {
    return cells.getFirst().size();
  }

  public boolean contains(final Position position) {
    return position.row() >= 0
        && position.row() < rows()
        && position.column() >= 0
        && position.column() < columns();
  }

  public List<Position> inputs() {
    return inputColumns.stream().map(column -> new Position(-1, column)).toList();
  }

  public List<Position> outputs() {
    return outputColumns.stream().map(column -> new Position(rows(), column)).toList();
  }

  Set<Position> endpoints() {
    final Set<Position> endpoints = new HashSet<>(inputs());
    endpoints.addAll(outputs());

    for (int row = 0; row < rows(); ++row) {
      for (int column = 0; column < columns(); ++column) {
        final Position position = new Position(row, column);
        if (cell(position).isNode()) {
          endpoints.add(position);
        }
      }
    }

    return endpoints;
  }

  public Cell cell(final Position position) {
    return cells.get(position.row()).get(position.column());
  }

  public enum Cell {
    T21,
    T30,
    DAMAGED;

    public boolean isNode() {
      return this != DAMAGED;
    }

    public boolean runsPrograms() {
      return this == T21;
    }
  }
}
