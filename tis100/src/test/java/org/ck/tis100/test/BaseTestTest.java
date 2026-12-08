package org.ck.tis100.test;

import static org.ck.tis100.core.Puzzle.Cell.T21;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.ck.tis100.core.Position;
import org.ck.tis100.core.Puzzle;
import org.ck.tis100.core.Score;
import org.ck.tis100.core.Segment;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

class BaseTestTest {
  // Two pass-through nodes stacked: 3 values take 8 cycles, on 2 nodes with 2 lines.
  private static final Score PASS_THROUGH = new Score(8, 2, 2);

  private static final class PassThrough extends Segment {
    PassThrough() {
      super(
          new Puzzle(List.of(List.of(T21), List.of(T21)), List.of(0), List.of(0)),
          Map.of(new Position(0, 0), "MOV UP, DOWN", new Position(1, 0), "MOV UP, DOWN"));
    }
  }

  private static final class Harness extends BaseTest {
    Harness(final ExpectedScores expectedScores) {
      super(
          new PassThrough(),
          expectedScores,
          List.of(new TestSetup(List.of(List.of(1, 2, 3)), List.of(List.of(1, 2, 3)))));
    }

    void runAll() throws Throwable {
      for (final DynamicTest test : eachSolutionReproducesItsRecordedScore().toList()) {
        test.getExecutable().execute();
      }
    }
  }

  @Test
  void aSegmentWithOneSolutionPassesWithTheSameScoreForBothRecords() {
    assertDoesNotThrow(new Harness(BaseTest.forBothRecords(PASS_THROUGH))::runAll);
  }

  @Test
  void aSegmentWithOneSolutionFailsWhenItsRecordsExpectDifferentScores() {
    final Harness harness =
        new Harness(new BaseTest.ExpectedScores(PASS_THROUGH, new Score(8, 2, 3)));

    assertThrows(AssertionFailedError.class, harness::runAll);
  }
}
