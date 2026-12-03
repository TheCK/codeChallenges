package org.ck.adventofcode.year2026;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.ToLongFunction;
import org.ck.adventofcode.util.AOCSolution;
import org.ck.codechallengelib.annotation.Solution;

@Solution(
    id = 20260301,
    name = "Day 3: Foggy Forest",
    url = "https://adventofcode.com/2026/day/3",
    category = "2026")
@Solution(
    id = 20260302,
    name = "Day 3: Foggy Forest - Part 2",
    url = "https://adventofcode.com/2026/day/3#part2",
    category = "2026")
public class Day03 extends AOCSolution {

  @Override
  protected void runPartOne(final Scanner in) {
    run(in, Day03::countSimpleSquares);
  }

  @Override
  protected void runPartTwo(final Scanner in) {
    run(in, Day03::countRotatedSquares);
  }

  private void run(final Scanner in, ToLongFunction<List<char[]>> counter) {
    final List<char[]> grid = new ArrayList<>();

    while (in.hasNextLine()) {
      grid.add(in.nextLine().toCharArray());
    }

    print(counter.applyAsLong(grid));
  }

  private static long countSimpleSquares(final List<char[]> grid) {
    long squares = 0;

    for (int y = 0; y < grid.size() - 1; ++y) {
      for (int x = 0; x < grid.get(y).length - 1; ++x) {
        if (grid.get(y)[x] == '#') {
          for (int offset = 1;
              offset < grid.get(y).length - x && offset < grid.size() - y;
              ++offset) {
            if (grid.get(y + offset)[x] == '#'
                && grid.get(y)[x + offset] == '#'
                && grid.get(y + offset)[x + offset] == '#') {
              ++squares;
            }
          }
        }
      }
    }

    return squares;
  }

  private static long countRotatedSquares(final List<char[]> grid) {
    long squares = 0;

    for (int y = 0; y < grid.size() - 1; ++y) {
      for (int x = 0; x < grid.get(y).length - 1; ++x) {
        if (grid.get(y)[x] == '#') {
          for (int yOffset = 0; yOffset < grid.size() - y; ++yOffset) {
            for (int xOffset = 1; xOffset < grid.get(y).length - x; ++xOffset) {
              if (x >= yOffset && grid.size() > y + yOffset + xOffset)
                if (grid.get(y + yOffset)[x + xOffset] == '#'
                    && grid.get(y + xOffset)[x - yOffset] == '#'
                    && grid.get(y + yOffset + xOffset)[x + xOffset - yOffset] == '#') {
                  ++squares;
                }
            }
          }
        }
      }
    }

    return squares;
  }
}
