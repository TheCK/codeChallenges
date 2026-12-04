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
    id = 150,
    name = "Self-Test Diagnostic",
    url = "https://www.zachtronics.com/tis-100/",
    category = "")
public class Segment00150 extends Segment {
  private static final Map<Position, String> SOURCES =
      Map.ofEntries(
          entry(new Position(0, 0), "MOV UP, DOWN"),
          entry(new Position(0, 2), "MOV RIGHT, DOWN"),
          entry(new Position(0, 3), "MOV UP, LEFT"),
          entry(new Position(1, 0), "MOV UP, DOWN"),
          entry(new Position(1, 2), "MOV UP, DOWN"),
          entry(new Position(2, 0), "MOV UP, DOWN"),
          entry(new Position(2, 2), "MOV UP, RIGHT"),
          entry(new Position(2, 3), "MOV LEFT, DOWN"));

  public Segment00150() {
    super(
        new Puzzle(
            List.of(
                List.of(T21, DAMAGED, T21, T21),
                List.of(T21, DAMAGED, T21, DAMAGED),
                List.of(T21, DAMAGED, T21, T21)),
            List.of(0, 3),
            List.of(0, 3)),
        SOURCES);
  }
}
