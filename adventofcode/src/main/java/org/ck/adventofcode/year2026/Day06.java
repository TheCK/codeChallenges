package org.ck.adventofcode.year2026;

import java.util.*;
import java.util.function.Function;
import org.apache.commons.lang3.NotImplementedException;
import org.ck.adventofcode.util.AOCSolution;
import org.ck.codechallengelib.annotation.Solution;

@Solution(
    id = 20260601,
    name = "Day 6: Obscured Airfield",
    url = "https://adventofcode.com/2026/day/6",
    category = "2026")
@Solution(
    id = 20260602,
    name = "Day 6: Obscured Airfield - Part 2",
    url = "https://adventofcode.com/2026/day/6#part2",
    category = "2026")
public class Day06 extends AOCSolution {

  @Override
  protected void runPartOne(final Scanner in) {
    run(in, grid -> String.valueOf(grid[grid.length / 2][grid[0].length / 2]));
  }

  @Override
  protected void runPartTwo(final Scanner in) {
    // some parameters come from the puzzle text, so this is left unused
    throw new NotImplementedException();
  }

  protected void runPartTwo(final Scanner in, final int wantedId, final Coordinate[] targetSystem) {
    run(in, grid -> Day06.getPart2Result(grid, wantedId, targetSystem));
  }

  private static String getPart2Result(
      final int[][] grid, final int wantedId, final Coordinate[] targetSystem) {

    final Coordinate[] referenceCoordinates = new Coordinate[3];
    Coordinate targetCoordinate = null;

    for (int y = 0; y < grid.length; ++y) {
      for (int x = 0; x < grid[y].length; ++x) {
        final int current = grid[y][x];
        if (current <= 3) {
          referenceCoordinates[current - 1] = new Coordinate(y, x);
        }

        if (current == wantedId) {
          targetCoordinate = new Coordinate(y, x);
        }
      }
    }

    final Transform transform = new Transform(referenceCoordinates, targetSystem);

    return transform.transform(Objects.requireNonNull(targetCoordinate)).toString();
  }

  private static int[][] buildGrid(final Map<Integer, Set<Integer>> lights) {
    final int dimensions = (int) Math.sqrt(lights.size());
    final int[][] grid = new int[dimensions][dimensions];

    final int firstId =
        lights.entrySet().stream()
            .filter(l -> l.getValue().size() == 2)
            .map(Map.Entry::getKey)
            .mapToInt(Integer::intValue)
            .min()
            .orElseThrow();

    grid[0][0] = firstId;
    grid[0][1] = lights.get(firstId).stream().mapToInt(Integer::intValue).min().orElseThrow();

    for (int x = 1; x < dimensions - 1; ++x) {
      final int current = grid[0][x];

      for (final int neighbour : lights.get(current)) {
        if (lights.get(neighbour).size() < 4 && grid[0][x - 1] != neighbour) {
          grid[0][x + 1] = neighbour;
          break;
        }
      }
    }

    for (int y = 0; y < dimensions - 1; ++y) {
      for (int x = 0; x < dimensions; ++x) {
        final int current = grid[y][x];

        for (final int neighbour : lights.get(current)) {
          if ((x > 0 && neighbour == grid[y][x - 1])
              || (y > 0 && neighbour == grid[y - 1][x])
              || (x < dimensions - 1 && grid[y][x + 1] == neighbour)) {
            continue;
          }

          grid[y + 1][x] = neighbour;
        }
      }
    }
    return grid;
  }

  private void run(final Scanner in, final Function<int[][], String> getResult) {
    final Map<Integer, Set<Integer>> lights = new HashMap<>();

    while (in.hasNextLine()) {
      final String[] lightsDefinition = in.nextLine().split("-");
      final String[] neighbours = lightsDefinition[1].split(",");

      final Integer lightId = Integer.valueOf(lightsDefinition[0]);

      for (final String neighbour : neighbours) {
        final Integer neighbourId = Integer.valueOf(neighbour);

        lights.computeIfAbsent(lightId, _ -> new HashSet<>()).add(neighbourId);
        lights.computeIfAbsent(neighbourId, _ -> new HashSet<>()).add(lightId);
      }
    }

    print(getResult.apply(buildGrid(lights)));
  }

  public record Coordinate(int y, int x) {
    @Override
    public String toString() {
      return "%d,%d".formatted(y, x);
    }
  }

  private record Transform(
      int xFromX, int xFromY, int xOffset, int yFromX, int yFromY, int yOffset) {
    public Transform(final Coordinate[] from, final Coordinate[] to) {
      final int x1 = from[0].x;
      final int y1 = from[0].y;

      final int x2 = from[1].x;
      final int y2 = from[1].y;

      final int x3 = from[2].x;
      final int y3 = from[2].y;

      final int u1 = to[0].x;
      final int v1 = to[0].y;

      final int u2 = to[1].x;
      final int v2 = to[1].y;

      final int u3 = to[2].x;
      final int v3 = to[2].y;

      final int det = x1 * (y2 - y3) - y1 * (x2 - x3) + (x2 * y3 - x3 * y2);

      final int xFromX = (u1 * (y2 - y3) - y1 * (u2 - u3) + (u2 * y3 - u3 * y2)) / det;
      final int xFromY = (x1 * (u2 - u3) - u1 * (x2 - x3) + (x2 * u3 - x3 * u2)) / det;
      final int xOffset =
          (x1 * (y2 * u3 - y3 * u2) - y1 * (x2 * u3 - x3 * u2) + u1 * (x2 * y3 - x3 * y2)) / det;

      final int yFromX = (v1 * (y2 - y3) - y1 * (v2 - v3) + (v2 * y3 - v3 * y2)) / det;
      final int yFromY = (x1 * (v2 - v3) - v1 * (x2 - x3) + (x2 * v3 - x3 * v2)) / det;
      final int yOffset =
          (x1 * (y2 * v3 - y3 * v2) - y1 * (x2 * v3 - x3 * v2) + v1 * (x2 * y3 - x3 * y2)) / det;

      this(xFromX, xFromY, xOffset, yFromX, yFromY, yOffset);
    }

    public Coordinate transform(Coordinate coordinate) {
      final int newX = xFromX * coordinate.x + xFromY * coordinate.y + xOffset;
      final int newY = yFromX * coordinate.x + yFromY * coordinate.y + yOffset;
      return new Coordinate(newY, newX);
    }
  }
}
