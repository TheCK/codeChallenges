package org.ck.tis100.core;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

final class InputFeed implements Node {
  private final Queue<Integer> values;
  private final Port port;

  InputFeed(final List<Integer> values, final Port port) {
    this.values = new ArrayDeque<>(values);
    this.port = port;
  }

  @Override
  public NodeState step() {
    if (port.busy()) {
      return NodeState.WRITE;
    }
    if (values.isEmpty()) {
      return NodeState.IDLE;
    }

    port.offer(values.remove());
    return NodeState.WRITE;
  }
}
