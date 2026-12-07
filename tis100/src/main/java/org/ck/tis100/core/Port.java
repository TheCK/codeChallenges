package org.ck.tis100.core;

import java.util.OptionalInt;

final class Port {
  private enum State {
    EMPTY,
    OFFERED,
    READABLE,
    TAKEN
  }

  private State state = State.EMPTY;
  private int value;

  void offer(final int value) {
    if (state != State.EMPTY) {
      throw new IllegalStateException("port is busy");
    }

    this.value = value;
    state = State.OFFERED;
  }

  OptionalInt take() {
    if (state != State.READABLE) {
      return OptionalInt.empty();
    }

    state = State.TAKEN;
    return OptionalInt.of(value);
  }

  boolean busy() {
    return state != State.EMPTY;
  }

  boolean commit() {
    return switch (state) {
      case OFFERED -> {
        state = State.READABLE;
        yield true;
      }
      case TAKEN -> {
        state = State.EMPTY;
        yield true;
      }
      case EMPTY, READABLE -> false;
    };
  }
}
