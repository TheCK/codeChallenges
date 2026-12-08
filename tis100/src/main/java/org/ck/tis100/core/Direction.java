package org.ck.tis100.core;

public enum Direction implements Operand.Destination {
  LEFT,
  RIGHT,
  UP,
  DOWN;

  Direction opposite() {
    return switch (this) {
      case LEFT -> RIGHT;
      case RIGHT -> LEFT;
      case UP -> DOWN;
      case DOWN -> UP;
    };
  }
}
