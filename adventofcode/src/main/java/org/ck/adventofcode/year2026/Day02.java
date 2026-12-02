package org.ck.adventofcode.year2026;

import java.util.Map;
import java.util.Scanner;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.ck.adventofcode.util.AOCSolution;
import org.ck.codechallengelib.annotation.Solution;

@Solution(
    id = 20260201,
    name = "Day 2: Fulminating Farmland",
    url = "https://adventofcode.com/2026/day/2",
    category = "2026")
@Solution(
    id = 20260202,
    name = "Day 2: Fulminating Farmland - Part 2",
    url = "https://adventofcode.com/2026/day/2#part2",
    category = "2026")
public class Day02 extends AOCSolution {
  private static final String WAYPOINTS = "roygbv";
  private static final String OPTIMAL_WAYPOINTS = "rvbgyo";

  @Override
  protected void runPartOne(final Scanner in) {
    final String program = in.nextLine();

    long distance = 0;
    int current = 0;
    for (final char nextWaypoint : program.toCharArray()) {
      final int next = WAYPOINTS.indexOf(nextWaypoint);

      distance += getSteps(current, next);
      current = next;
    }

    print(distance);
  }

  @Override
  protected void runPartTwo(final Scanner in) {
    final String program = in.nextLine();

    final Map<Integer, Long> occurrences =
        program
            .chars()
            .boxed()
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

    long distance = 0;
    int lastWaypoint = 'r';
    for (final int waypoint : OPTIMAL_WAYPOINTS.toCharArray()) {
      if (!occurrences.containsKey(waypoint)) {
        continue;
      }

      distance += getSteps(WAYPOINTS.indexOf(lastWaypoint), WAYPOINTS.indexOf(waypoint));
      distance += (occurrences.get(waypoint) - 1) * WAYPOINTS.length();

      lastWaypoint = waypoint;
    }

    print(distance);
  }

  private static int getSteps(final int start, final int end) {
    return Math.floorMod(end - start - 1, WAYPOINTS.length()) + 1;
  }
}
