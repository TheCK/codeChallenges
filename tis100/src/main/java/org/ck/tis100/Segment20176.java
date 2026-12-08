package org.ck.tis100;

import static java.util.Map.entry;
import static org.ck.tis100.core.Puzzle.Cell.DAMAGED;
import static org.ck.tis100.core.Puzzle.Cell.T21;

import java.util.List;
import java.util.Map;
import org.ck.codechallengelib.annotation.Solution;
import org.ck.tis100.core.Position;
import org.ck.tis100.core.Puzzle;
import org.ck.tis100.core.Segment;

@Solution(
    id = 20176,
    name = "Differential Converter",
    url = "https://www.zachtronics.com/tis-100/",
    category = "")
public class Segment20176 extends Segment {
  private static final Map<Position, String> FEWEST_CYCLES =
      Map.ofEntries(
          entry(new Position(0, 1), "MOV UP, RIGHT"),
          entry(
              new Position(0, 2),
              """
              MOV UP, ACC
              SUB LEFT
              MOV ACC, DOWN
              """),
          entry(
              new Position(1, 1),
              """
              MOV RIGHT, ACC
              NEG
              MOV ACC, DOWN
              """),
          entry(
              new Position(1, 2),
              """
              MOV UP, ACC
              MOV ACC, LEFT
              MOV ACC, DOWN
              """),
          entry(new Position(2, 1), "MOV UP, DOWN"),
          entry(new Position(2, 2), "MOV UP, DOWN"));

  private static final Map<Position, String> FEWEST_NODES_AND_LINES =
      Map.ofEntries(
          entry(
              new Position(0, 1),
              """
              MOV UP, ACC
              SUB RIGHT
              MOV ACC, DOWN
              NEG
              MOV ACC, DOWN
              """),
          entry(new Position(0, 2), "MOV UP, LEFT"),
          entry(new Position(1, 1), "MOV UP, DOWN"),
          entry(
              new Position(2, 1),
              """
              MOV UP, DOWN
              MOV UP, RIGHT
              """),
          entry(new Position(2, 2), "MOV LEFT, DOWN"));

  public Segment20176() {
    super(
        new Puzzle(
            List.of(
                List.of(T21, T21, T21, T21),
                List.of(T21, T21, T21, DAMAGED),
                List.of(T21, T21, T21, T21)),
            List.of(1, 2),
            List.of(1, 2)),
        FEWEST_CYCLES,
        FEWEST_NODES_AND_LINES);
  }
}
