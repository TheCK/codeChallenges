package org.ck.tis100.core;

import java.util.EnumSet;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;

final class Slot {
  private static final Set<Direction> EVERY_DIRECTION = EnumSet.allOf(Direction.class);

  private record Offer(int value, Set<Direction> towards, Consumer<Direction> onTaken) {}

  private sealed interface State {}

  private record Empty() implements State {}

  private record Offered(Offer offer) implements State {}

  private record Readable(Offer offer) implements State {}

  private record Taken(Offer offer, Direction reader) implements State {}

  private static final State EMPTY = new Empty();

  private State state = EMPTY;

  void offer(final int value, final Direction towards) {
    offer(new Offer(value, EnumSet.of(towards), _ -> {}));
  }

  void offerToAny(final int value, final Consumer<Direction> onTaken) {
    offer(new Offer(value, EVERY_DIRECTION, onTaken));
  }

  private void offer(final Offer offer) {
    if (busy()) {
      throw new IllegalStateException("slot is busy");
    }
    state = new Offered(offer);
  }

  OptionalInt takeFrom(final Direction side) {
    final Direction reader = side.opposite();
    if (!(state instanceof Readable(final Offer offer)) || !offer.towards().contains(reader)) {
      return OptionalInt.empty();
    }

    state = new Taken(offer, reader);
    return OptionalInt.of(offer.value());
  }

  boolean busy() {
    return !(state instanceof Empty);
  }

  boolean commit() {
    switch (state) {
      case Offered(final Offer offer) -> state = new Readable(offer);
      case Taken(final Offer offer, final Direction reader) -> {
        offer.onTaken().accept(reader);
        state = EMPTY;
      }
      case Empty _, Readable _ -> {
        return false;
      }
    }
    return true;
  }
}
