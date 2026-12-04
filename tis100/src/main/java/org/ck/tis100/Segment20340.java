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
    id = 20340,
    name = "Signal Compactor",
    url = "https://www.zachtronics.com/tis-100/",
    category = "")
public class Segment20340 extends Segment {
  private static final Map<Position, String> SOURCES =
      Map.ofEntries(
          entry(new Position(0, 0), "MOV UP, DOWN"),
          entry(new Position(1, 0), "MOV UP, DOWN"),
          entry(new Position(2, 0), "MOV UP, RIGHT"),
          entry(
              new Position(2, 1),
              """
              START:
              MOV LEFT, ACC
              MOV ACC, RIGHT
              JGZ TRUE
              MOV 0, DOWN
              JMP START
              TRUE:
              MOV 1, DOWN
              """),
          entry(
              new Position(2, 2),
              """
              START:
              MOV LEFT, ACC
              MOV ACC, RIGHT
              JEZ TRUE
              MOV 0, DOWN
              JMP START
              TRUE:
              MOV 1, DOWN
              """),
          entry(
              new Position(2, 3),
              """
              START:
              MOV LEFT, ACC
              JLZ TRUE
              MOV 0, DOWN
              JMP START
              TRUE:
              MOV 1, DOWN
              """));

  public Segment20340() {
    super(
        new Puzzle(
            List.of(
                List.of(T21, T21, T21, T21),
                List.of(T21, DAMAGED, DAMAGED, DAMAGED),
                List.of(T21, T21, T21, T21)),
            List.of(0),
            List.of(1, 2, 3)),
        SOURCES);
  }
}
