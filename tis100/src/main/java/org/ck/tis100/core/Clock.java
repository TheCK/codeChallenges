package org.ck.tis100.core;

import java.util.List;

final class Clock {
  private final List<Node> nodes;
  private int ticks;

  Clock(final List<? extends Node> nodes) {
    this.nodes = List.copyOf(nodes);
  }

  boolean tick() {
    boolean anyRunning = false;
    for (final Node node : nodes) {
      anyRunning |= node.step() == NodeState.RUN;
    }

    boolean anyMoved = false;
    for (final Node node : nodes) {
      anyMoved |= node.commit();
    }

    ++ticks;
    return anyRunning || anyMoved;
  }

  int ticks() {
    return ticks;
  }
}
