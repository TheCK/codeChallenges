package org.ck.tis100.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.ck.tis100.core.RunResult;
import org.ck.tis100.core.Score;
import org.ck.tis100.core.Segment;
import org.ck.tis100.core.Simulator;
import org.ck.tis100.core.Solution;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

public abstract class BaseTest {

  public record ExpectedScores(Score fewestCycles, Score fewestNodesAndLines) {}

  private final Segment segment;
  private final ExpectedScores expectedScores;
  private final List<TestSetup> testSetups;

  public BaseTest(
      final Segment segment,
      final ExpectedScores expectedScores,
      final List<TestSetup> testSetups) {
    this.segment = segment;
    this.expectedScores = expectedScores;
    this.testSetups = testSetups;
  }

  protected static ExpectedScores forBothRecords(final Score score) {
    return new ExpectedScores(score, score);
  }

  @TestFactory
  Stream<DynamicTest> eachSolutionReproducesItsRecordedScore() {
    return Stream.concat(
        dynamicTests("fewest cycles", segment.fewestCycles(), expectedScores.fewestCycles()),
        dynamicTests(
            "fewest nodes and lines",
            segment.fewestNodesAndLines(),
            expectedScores.fewestNodesAndLines()));
  }

  private Stream<DynamicTest> dynamicTests(
      final String name, final Solution solution, final Score expectedScore) {
    return IntStream.range(0, testSetups.size())
        .mapToObj(i ->
            dynamicTest(
                "%s, test %d".formatted(name, i + 1),
                () -> check(solution, expectedScore, testSetups.get(i))));
  }

  private static void check(
      final Solution solution, final Score expectedScore, final TestSetup testSetup) {
    final RunResult result =
        Simulator.run(
            solution,
            testSetup.inputs(),
            testSetup.expectedOutputs().stream().map(List::size).toList());

    final RunResult.Completed completed =
        assertInstanceOf(
            RunResult.Completed.class, result, () -> "run did not complete: " + result);
    assertEquals(testSetup.expectedOutputs(), completed.outputs());
    assertEquals(expectedScore, completed.score());
  }
}
