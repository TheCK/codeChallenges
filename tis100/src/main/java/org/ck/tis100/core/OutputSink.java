package org.ck.tis100.core;

import java.util.ArrayList;
import java.util.List;

final class OutputSink implements Node {
  private final Slot source;
  private final Direction side;
  private final List<Integer> values = new ArrayList<>();

  OutputSink(final Slot source, final Direction side) {
    this.source = source;
    this.side = side;
  }

  @Override
  public NodeState step() {
    source.takeFrom(side).ifPresent(values::add);
    return NodeState.READ;
  }

  @Override
  public boolean commit() {
    return false;
  }

  List<Integer> values() {
    return values;
  }
}
