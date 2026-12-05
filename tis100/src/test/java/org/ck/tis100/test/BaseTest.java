package org.ck.tis100.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.ck.tis100.core.Goal;
import org.ck.tis100.core.RunResult;
import org.ck.tis100.core.Score;
import org.ck.tis100.core.Segment;
import org.ck.tis100.core.Simulator;
import org.ck.tis100.core.Solution;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

public abstract class BaseTest {

  private final Segment segment;
  private final Map<Set<Goal>, Score> expectedScores;
  private final List<TestSetup> testSetups;

  /**
   * @param expectedScores the recorded score of each distinct solution, keyed by the goals it
   *     serves exactly as {@link Segment#solutions()} groups them; every test case must reach it
   */
  public BaseTest(
      final Segment segment,
      final Map<Set<Goal>, Score> expectedScores,
      final List<TestSetup> testSetups) {
    this.segment = segment;
    this.expectedScores = expectedScores;
    this.testSetups = testSetups;
  }

  /** The expected scores of a segment whose one solution serves every goal. */
  protected static Map<Set<Goal>, Score> forEveryGoal(final Score score) {
    return Map.of(EnumSet.allOf(Goal.class), score);
  }

  @TestFactory
  Stream<DynamicTest> eachSolutionReproducesItsRecordedScore() {
    final DynamicTest grouping =
        dynamicTest(
            "solutions serve the goals the scores were recorded for",
            () -> assertEquals(expectedScores.keySet(), segment.solutions().keySet()));

    return Stream.concat(
        Stream.of(grouping),
        segment.solutions().entrySet().stream()
            .flatMap(entry ->
                IntStream.range(0, testSetups.size())
                    .mapToObj(i ->
                        dynamicTest(
                            "%s, test %d".formatted(entry.getKey(), i + 1),
                            () ->
                                check(
                                    entry.getValue(),
                                    expectedScores.get(entry.getKey()),
                                    testSetups.get(i))))));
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
