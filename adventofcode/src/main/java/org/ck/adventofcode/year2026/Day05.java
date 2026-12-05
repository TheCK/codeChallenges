package org.ck.adventofcode.year2026;

import java.util.*;
import org.ck.adventofcode.util.AOCSolution;
import org.ck.codechallengelib.annotation.Solution;

@Solution(
    id = 20260501,
    name = "Day 5: Rhythmic Factory",
    url = "https://adventofcode.com/2026/day/5",
    category = "2026")
@Solution(
    id = 20260502,
    name = "Day 5: Rhythmic Factory - Part 2",
    url = "https://adventofcode.com/2026/day/5#part2",
    category = "2026")
public class Day05 extends AOCSolution {
  private static final long DISPLAY_LIMIT = 10000;

  @Override
  protected void runPartOne(final Scanner in) {
    run(in, 3);
  }

  @Override
  protected void runPartTwo(final Scanner in) {
    run(in, Long.MAX_VALUE);
  }

  private void run(final Scanner in, final long maxButtons) {
    final Set<Button> buttons = parseButtons(in.nextLine().split(" "));

    Set<Long> uniqueNumbers = new HashSet<>(List.of(0L));

    for (long i = 0; i < maxButtons; ++i) {
      final Set<Long> newUniqueNumbers = new HashSet<>(uniqueNumbers);

      for (final long uniqueNumber : uniqueNumbers) {
        for (final Button button : buttons) {
          final long result = button.press(uniqueNumber);

          if (result < DISPLAY_LIMIT) {
            newUniqueNumbers.add(result);
          }
        }
      }

      if (newUniqueNumbers.size() == uniqueNumbers.size()) {
        break;
      }

      uniqueNumbers = newUniqueNumbers;
    }

    print(uniqueNumbers.stream().mapToLong(Long::longValue).sum());
  }

  private static Set<Button> parseButtons(final String[] buttonLabels) {
    final Set<Button> buttons = new HashSet<>();

    for (final String buttonLabel : buttonLabels) {
      final Button button =
          switch (buttonLabel.length()) {
            case 3 -> new Button.Digit(buttonLabel.charAt(1) - '0');
            case 4 -> {
              if (buttonLabel.charAt(1) == '*') {
                yield new Button.Multiply(buttonLabel.charAt(2) - '0');
              }

              yield new Button.Divide(buttonLabel.charAt(2) - '0');
            }
            case 5 -> new Button.Octal();
            case 6 -> {
              if ("[bksp]".equals(buttonLabel)) {
                yield new Button.Backspace();
              }

              yield new Button.Replace(buttonLabel.charAt(1), buttonLabel.charAt(4));
            }
            default -> throw new IllegalArgumentException();
          };

      buttons.add(button);
    }

    return buttons;
  }

  private sealed interface Button {
    long press(long current);

    record Digit(long value) implements Button {
      @Override
      public long press(final long current) {
        return current * 10 + value;
      }
    }

    record Multiply(long value) implements Button {
      @Override
      public long press(final long current) {
        return current * value;
      }
    }

    record Divide(long value) implements Button {
      @Override
      public long press(final long current) {
        return current / value;
      }
    }

    record Replace(char oldDigit, char newDigit) implements Button {
      @Override
      public long press(final long current) {
        return Long.parseLong(String.valueOf(current).replace(oldDigit, newDigit));
      }
    }

    record Octal() implements Button {
      @Override
      public long press(final long current) {
        return Long.parseLong(Long.toString(current, 8));
      }
    }

    record Backspace() implements Button {
      @Override
      public long press(final long current) {
        return current / 10;
      }
    }
  }
}
