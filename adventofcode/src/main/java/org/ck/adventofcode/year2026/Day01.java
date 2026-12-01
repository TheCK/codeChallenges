package org.ck.adventofcode.year2026;

import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.ck.adventofcode.util.AOCSolution;
import org.ck.codechallengelib.annotation.Solution;

@Solution(
    id = 20260101,
    name = "Day 1: Dusty Shed",
    url = "https://adventofcode.com/2026/day/1",
    category = "2026")
@Solution(
    id = 20260102,
    name = "Day 1: Dusty Shed - Part 2",
    url = "https://adventofcode.com/2026/day/1#part2",
    category = "2026")
public class Day01 extends AOCSolution {

  @Override
  protected void runPartOne(final Scanner in) {
    run(in, Map.Entry.<Long, Long>comparingByValue().reversed());
  }

  @Override
  protected void runPartTwo(final Scanner in) {
    run(in, Map.Entry.comparingByValue());
  }

  private void run(final Scanner in, final Comparator<Map.Entry<Long, Long>> comparator) {
    final List<String> lines = new ArrayList<>();
    while (in.hasNextLine()) {
      lines.add(in.nextLine());
    }

    print(
        lines.stream()
            .map(Long::valueOf)
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
            .entrySet()
            .stream()
            .sorted(comparator)
            .limit(3)
            .map(Map.Entry::getKey)
            .reduce(1L, (a, b) -> a * b));
  }
}
