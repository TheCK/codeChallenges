package org.ck.tis100.core;

import java.util.ArrayList;
import java.util.List;

final class OutputSink implements Node {
  private final Port port;
  private final List<Integer> values = new ArrayList<>();

  OutputSink(final Port port) {
    this.port = port;
  }

  @Override
  public NodeState step() {
    port.take().ifPresent(values::add);
    return NodeState.READ;
  }

  List<Integer> values() {
    return values;
  }
}
