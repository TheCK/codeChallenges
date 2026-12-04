package org.ck.tis100.core;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public abstract class Segment {
  private final Map<Set<Goal>, Solution> solutions;

  protected Segment(final Puzzle puzzle, final Map<Position, String> sources) {
    this(puzzle, _ -> sources);
  }

  protected Segment(final Puzzle puzzle, final Function<Goal, Map<Position, String>> sources) {
    final Map<Map<Position, String>, Set<Goal>> goalsBySources = new LinkedHashMap<>();

    for (final Goal goal : Goal.values()) {
      goalsBySources
          .computeIfAbsent(sources.apply(goal), _ -> EnumSet.noneOf(Goal.class))
          .add(goal);
    }

    final Map<Set<Goal>, Solution> solutions = new LinkedHashMap<>();
    goalsBySources.forEach(
        (source, goals) ->
            solutions.put(Collections.unmodifiableSet(goals), new Solution(puzzle, source)));
    this.solutions = Collections.unmodifiableMap(solutions);
  }

  public final Map<Set<Goal>, Solution> solutions() {
    return solutions;
  }

  public final Solution solutionFor(final Goal goal) {
    return solutions.entrySet().stream()
        .filter(entry -> entry.getKey().contains(goal))
        .findFirst()
        .orElseThrow()
        .getValue();
  }
}
