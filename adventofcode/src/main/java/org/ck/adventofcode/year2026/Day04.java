package org.ck.adventofcode.year2026;

import java.util.*;
import java.util.function.ToLongFunction;
import org.ck.adventofcode.util.AOCSolution;
import org.ck.codechallengelib.annotation.Solution;

@Solution(
    id = 20260401,
    name = "Day 4: Perilous Pier",
    url = "https://adventofcode.com/2026/day/4",
    category = "2026")
@Solution(
    id = 20260402,
    name = "Day 4: Perilous Pier - Part 2",
    url = "https://adventofcode.com/2026/day/4#part2",
    category = "2026")
public class Day04 extends AOCSolution {

  @Override
  protected void runPartOne(final Scanner in) {
    run(in, barcodes -> barcodes.stream().mapToLong(Day04::getInstructionsNeeded).sum());
  }

  @Override
  protected void runPartTwo(final Scanner in) {
    run(in, barcodes -> getInstructionsNeeded(String.join("", barcodes)));
  }

  private void run(final Scanner in, final ToLongFunction<List<String>> getInstructions) {
    final List<String> barcodes = new ArrayList<>();

    while (in.hasNextLine()) {
      barcodes.add(in.nextLine());
    }

    print(getInstructions.applyAsLong(barcodes));
  }

  private static long getInstructionsNeeded(final String barcode) {
    for (int length = 1; length < barcode.length(); ++length) {
      if (hasPeriod(barcode, length)) {
        return length;
      }
    }

    return barcode.length();
  }

  private static boolean hasPeriod(final String barcode, final int length) {
    final char[] pattern = new char[length];
    barcode.getChars(0, length, pattern, 0);

    for (int i = length; i < barcode.length(); ++i) {
      final int index = i % length;

      final char codeChar = barcode.charAt(i);
      final char patternChar = pattern[index];

      if (codeChar == '?' || codeChar == patternChar) {
        continue;
      }

      if (patternChar != '?') {
        return false;
      }

      pattern[index] = codeChar;
    }

    return true;
  }
}
