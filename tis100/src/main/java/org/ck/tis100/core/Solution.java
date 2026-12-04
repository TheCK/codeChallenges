package org.ck.tis100.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Solution {
  private static final Program EMPTY = new Program(List.of());

  private final Puzzle puzzle;
  private final Map<Position, Program> programs;

  public Solution(final Puzzle puzzle, final Map<Position, String> sources) {
    this.puzzle = puzzle;
    final Map<Position, Program> parsed = new HashMap<>();

    sources.forEach(
        (position, source) -> {
          if (!puzzle.contains(position)) {
            throw new IllegalArgumentException(
                "%s is outside the grid of %d rows and %d columns"
                    .formatted(describe(position), puzzle.rows(), puzzle.columns()));
          }

          if (!puzzle.cell(position).runsPrograms()) {
            throw new IllegalArgumentException(
                "%s: a %s cell cannot hold a program"
                    .formatted(describe(position), puzzle.cell(position)));
          }
          parsed.put(position, parse(position, source));
        });

    this.programs = Map.copyOf(parsed);
  }

  private static Program parse(final Position position, final String source) {
    try {
      return ProgramParser.parse(source.lines().toList());
    } catch (ProgramParseException e) {
      throw new IllegalArgumentException("%s: %s".formatted(describe(position), e.getMessage()), e);
    }
  }

  private static String describe(final Position position) {
    return "node at row %d, column %d".formatted(position.row(), position.column());
  }

  public Puzzle puzzle() {
    return puzzle;
  }

  public Program program(final Position position) {
    return programs.getOrDefault(position, EMPTY);
  }

  public int nodes() {
    return (int) programs.values().stream().filter(p -> p.loc() > 0).count();
  }

  public int loc() {
    return programs.values().stream().mapToInt(Program::loc).sum();
  }
}
