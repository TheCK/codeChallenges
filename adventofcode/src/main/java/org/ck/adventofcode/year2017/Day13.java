package org.ck.adventofcode.year2017;

import java.util.*;
import java.util.function.BiPredicate;
import org.ck.adventofcode.util.AOCSolution;
import org.ck.codechallengelib.annotation.Solution;

@Solution(
    id = 20171301,
    name = "Day 13: Packet Scanners",
    url = "https://adventofcode.com/2017/day/13",
    category = "2017")
@Solution(
    id = 20171302,
    name = "Day 13: Packet Scanners - Part 2",
    url = "https://adventofcode.com/2017/day/13#part2",
    category = "2017")
public class Day13 extends AOCSolution {
  @Override
  protected void runPartOne(final Scanner in) {
    run(
        in,
        (_, testResult) -> {
          print(testResult.severity);
          return true;
        });
  }

  @Override
  protected void runPartTwo(final Scanner in) {
    run(
        in,
        (delay, testResult) -> {
          if (!testResult.found) {
            print(delay);
            return true;
          }

          return false;
        });
  }

  private void run(final Scanner in, final BiPredicate<Long, TestResult> tester) {
    final Map<Long, Long> scanners = new HashMap<>();

    while (in.hasNextLine()) {
      final String[] parts = in.nextLine().split(": ");

      scanners.put(Long.valueOf(parts[0]), Long.valueOf(parts[1]));
    }

    for (long delay = 0; delay <= 10000000; ++delay) {
      final TestResult testResult = getSeverity(scanners, delay);

      if (tester.test(delay, testResult)) {
        break;
      }
    }
  }

  private static TestResult getSeverity(final Map<Long, Long> scanners, final long delay) {
    boolean found = false;
    long severity = 0;

    for (Map.Entry<Long, Long> scanner : scanners.entrySet()) {
      if ((scanner.getKey() + delay) % (scanner.getValue() + scanner.getValue() - 2) == 0) {
        found = true;
        severity += scanner.getKey() * scanner.getValue();
      }
    }

    return new TestResult(found, severity);
  }

  private record TestResult(boolean found, long severity) {}
}
