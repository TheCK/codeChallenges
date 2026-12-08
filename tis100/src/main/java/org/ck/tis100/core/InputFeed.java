package org.ck.tis100.core;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

final class InputFeed implements Node {
  private final Queue<Integer> values;
  private final Slot slot;
  private final Direction towards;

  InputFeed(final List<Integer> values, final Slot slot, final Direction towards) {
    this.values = new ArrayDeque<>(values);
    this.slot = slot;
    this.towards = towards;
  }

  @Override
  public NodeState step() {
    if (slot.busy()) {
      return NodeState.WRITE;
    }
    if (values.isEmpty()) {
      return NodeState.IDLE;
    }

    slot.offer(values.remove(), towards);
    return NodeState.WRITE;
  }

  @Override
  public boolean commit() {
    return slot.commit();
  }
}
