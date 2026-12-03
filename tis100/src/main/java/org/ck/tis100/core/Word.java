package org.ck.tis100.core;

public final class Word {
  private static final int MIN = -999;
  private static final int MAX = 999;

  private Word() {}

  public static boolean holds(final int value) {
    return value >= MIN && value <= MAX;
  }

  public static int saturate(final int value) {
    return Math.clamp(value, MIN, MAX);
  }

  public static void require(final int value, final String what) {
    if (!holds(value)) {
      throw new IllegalArgumentException("%s %d is out of range".formatted(what, value));
    }
  }
}
