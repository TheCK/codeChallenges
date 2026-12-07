package org.ck.tis100.core;

import java.util.Collection;
import java.util.List;

final class Clock {
  private final List<Node> nodes;
  private final List<Port> ports;
  private int ticks;

  Clock(final List<? extends Node> nodes, final Collection<Port> ports) {
    this.nodes = List.copyOf(nodes);
    this.ports = List.copyOf(ports);
  }

  boolean tick() {
    boolean anyRunning = false;
    for (final Node node : nodes) {
      anyRunning |= node.step() == NodeState.RUN;
    }

    boolean anyMoved = false;
    for (final Port port : ports) {
      anyMoved |= port.commit();
    }

    ++ticks;
    return anyRunning || anyMoved;
  }

  int ticks() {
    return ticks;
  }
}
