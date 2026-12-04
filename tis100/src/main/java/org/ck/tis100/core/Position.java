package org.ck.tis100.core;

public record Position(int row, int column) {
  public Position neighbour(final Direction direction) {
    return switch (direction) {
      case UP -> new Position(row - 1, column);
      case DOWN -> new Position(row + 1, column);
      case LEFT -> new Position(row, column - 1);
      case RIGHT -> new Position(row, column + 1);
    };
  }
}
