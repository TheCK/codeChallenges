package org.ck.tis100.core;

import java.util.Map;

public abstract class Segment {
  private final Solution fewestCycles;
  private final Solution fewestNodesAndLines;

  protected Segment(final Puzzle puzzle, final Map<Position, String> sources) {
    this(puzzle, sources, sources);
  }

  protected Segment(
      final Puzzle puzzle,
      final Map<Position, String> fewestCycles,
      final Map<Position, String> fewestNodesAndLines) {
    this.fewestCycles = new Solution(puzzle, fewestCycles);
    this.fewestNodesAndLines = new Solution(puzzle, fewestNodesAndLines);
  }

  public final Solution fewestCycles() {
    return fewestCycles;
  }

  public final Solution fewestNodesAndLines() {
    return fewestNodesAndLines;
  }
}
