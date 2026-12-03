package org.ck.tis100.core;

public final class ProgramParseException extends IllegalArgumentException {
  private final int line;

  public ProgramParseException(final int line, final String source, final String reason) {
    super("line %d: %s: \"%s\"".formatted(line, reason, source.strip()));
    this.line = line;
  }

  public int line() {
    return line;
  }
}
