package org.ck.adventofcode.year2026;

import java.util.Scanner;
import org.ck.adventofcode.util.BaseAOCTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class Day06Test extends BaseAOCTest {
  @ParameterizedTest
  @ValueSource(strings = {"01a"})
  void testPartOneExamples(final String name) throws Exception {
    runTest(new Day06()::partOne, "day06/%s".formatted(name));
  }

  @ParameterizedTest
  @ValueSource(strings = {"02a"})
  void testPartTwoExamples(final String name) throws Exception {
    runTest(
        () -> {
          try (final Scanner in = new Scanner(System.in)) {
            new Day06()
                .runPartTwo(
                    in,
                    7,
                    new Day06.Coordinate[] {
                      new Day06.Coordinate(11, 20),
                      new Day06.Coordinate(10, 22),
                      new Day06.Coordinate(12, 20)
                    });
          }
        },
        "day06/%s".formatted(name));
  }

  @Test
  @Override
  protected void testPartTwo() throws Exception {
    runEncryptedTest(
        () -> {
          try (final Scanner in = new Scanner(System.in)) {
            new Day06()
                .runPartTwo(
                    in,
                    2026,
                    new Day06.Coordinate[] {
                      new Day06.Coordinate(47, 30),
                      new Day06.Coordinate(29, 59),
                      new Day06.Coordinate(56, 35)
                    });
          }
        },
        "day06/02");
  }
}
