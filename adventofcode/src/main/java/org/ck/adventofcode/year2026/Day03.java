package org.ck.adventofcode.year2026;

import java.util.Scanner;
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
    run(in, false);
  }

  @Override
  protected void runPartTwo(final Scanner in) {
    run(in, true);
  }

  private void run(final Scanner in, final boolean allowRotation) {
    final char[][] grid = in.tokens().map(String::toCharArray).toArray(char[][]::new);

    final int height = grid.length;
    final int width = grid[0].length;

    long squares = 0;

    for (int y = 0; y < height - 1; ++y) {
      for (int x = 0; x < width - 1; ++x) {
        if (grid[y][x] != '#') {
          continue;
        }

        final int maxDy = allowRotation ? x : 0;
        for (int dy = 0; dy <= maxDy; ++dy) {
          for (int dx = 1; x + dx < width && y + dy + dx < height; ++dx) {
            if (grid[y + dy][x + dx] == '#'
                && grid[y + dx][x - dy] == '#'
                && grid[y + dy + dx][x + dx - dy] == '#') {
              ++squares;
            }
          }
        }
      }
    }

    print(squares);
  }
}
