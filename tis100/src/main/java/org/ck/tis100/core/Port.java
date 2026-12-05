package org.ck.tis100.core;

import java.util.Optional;
import java.util.OptionalInt;

public class Port {
  private int cycleOfValue = 0;
  private Integer value;
  private Runnable readCallback;

  private final Runnable onTransfer;

  public Port() {
    this(() -> {});
  }

  Port(final Runnable onTransfer) {
    this.onTransfer = onTransfer;
  }

  public boolean write(final int value, final int cycle, final Runnable readCallback) {
    if (this.value == null) {
      this.value = value;
      this.cycleOfValue = cycle;
      this.readCallback = readCallback;
      onTransfer.run();
      return true;
    }

    return false;
  }

  public OptionalInt read(final int cycle) {
    final Optional<Readable> readable = getReadable(cycle);
    if (readable.isEmpty()) {
      return OptionalInt.empty();
    }

    readable.get().confirmRead().run();
    return OptionalInt.of(readable.get().value());
  }

  public OptionalInt peek() {
    if (value != null) {
      return OptionalInt.of(value);
    }

    return OptionalInt.empty();
  }

  public Optional<Readable> getReadable(int cycle) {
    if (cycle > cycleOfValue && value != null) {
      return Optional.of(
          new Readable(
              value,
              () -> {
                readCallback.run();

                value = null;
                readCallback = null;
                onTransfer.run();
              }));
    }

    return Optional.empty();
  }
}
