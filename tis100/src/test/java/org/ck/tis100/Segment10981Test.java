package org.ck.tis100;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.ck.tis100.core.Goal;
import org.ck.tis100.core.Score;
import org.ck.tis100.test.BaseTest;
import org.ck.tis100.test.TestSetup;

class Segment10981Test extends BaseTest {

  private static final List<Integer> TEST_1_INPUT_2 =
      List.of(
          66, 34, 88, 91, 53, 96, 96, 47, 68, 83, 59, 58, 56, 15, 81, 18, 95, 44, 72, 66, 14, 81,
          43, 45, 23, 72, 33, 23, 29, 30, 58, 75, 44, 62, 38, 60, 82, 24, 52);
  private static final List<Integer> TEST_1_EXPECTED_3 =
      TEST_1_INPUT_2.stream().map(x -> 2 * x).toList();

  private static final List<Integer> TEST_2_INPUT_2 =
      List.of(
          10, 55, 44, 84, 35, 87, 54, 81, 40, 31, 58, 91, 40, 68, 34, 87, 84, 69, 30, 52, 44, 66,
          24, 57, 76, 48, 75, 33, 75, 63, 87, 52, 80, 55, 79, 45, 83, 95, 93);
  private static final List<Integer> TEST_2_EXPECTED_3 =
      TEST_2_INPUT_2.stream().map(x -> 2 * x).toList();

  private static final List<Integer> TEST_3_INPUT_2 =
      List.of(
          37, 57, 21, 25, 74, 30, 18, 97, 84, 39, 53, 74, 37, 81, 75, 55, 58, 80, 49, 68, 35, 67,
          22, 79, 29, 66, 46, 45, 25, 72, 13, 70, 48, 43, 25, 23, 33, 52, 50);
  private static final List<Integer> TEST_3_EXPECTED_3 =
      TEST_3_INPUT_2.stream().map(x -> 2 * x).toList();

  private static final Score FEWEST_CYCLES = new Score(84, 6, 11 /* 10 TODO fix write to any */);
  private static final Score FEWEST_NODES_AND_LINES = new Score(160, 4, 6);

  public Segment10981Test() {
    super(
        new Segment10981(),
        Map.of(
            Set.of(Goal.CYCLES), FEWEST_CYCLES,
            Set.of(Goal.NODES, Goal.LINES), FEWEST_NODES_AND_LINES),
        List.of(
            new TestSetup(List.of(TEST_1_INPUT_2), List.of(TEST_1_EXPECTED_3)),
            new TestSetup(List.of(TEST_2_INPUT_2), List.of(TEST_2_EXPECTED_3)),
            new TestSetup(List.of(TEST_3_INPUT_2), List.of(TEST_3_EXPECTED_3))));
  }
}
