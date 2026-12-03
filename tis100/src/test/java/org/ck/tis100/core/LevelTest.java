package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import org.ck.tis100.core.Level.NodeDefinition;
import org.ck.tis100.core.Level.NodeType;
import org.junit.jupiter.api.Test;

class LevelTest {

  @Test
  void nodesWithoutInstructionsDoNotCountAsUsedNodes() {
    final NodeDefinition[][] definitions = {
      {new NodeDefinition(NodeType.T21, List.of("MOV UP, DOWN"))},
      {new NodeDefinition(NodeType.T21, List.of("# only a comment", "IDLE:"))}
    };
    final List<Queue<Integer>> inputs = List.of(new ArrayDeque<>(List.of(5)), new ArrayDeque<>());
    final List<List<Integer>> outputs = List.of(new ArrayList<>(), new ArrayList<>());

    final RunResult result = new Level(definitions, inputs, outputs).run(List.of(1, 0));

    assertEquals(List.of(List.of(5), List.of()), outputs);
    assertEquals(1, result.nodes());
    assertEquals(1, result.loc());
  }

  @Test
  void inputsOutsideTheWordRangeAreRejectedNamingTheirColumn() {
    final NodeDefinition[][] definitions = {
      {new NodeDefinition(NodeType.T21, List.of("MOV UP, DOWN"))},
      {new NodeDefinition(NodeType.T21, List.of("MOV UP, DOWN"))}
    };

    final List<Queue<Integer>> inputs =
        List.of(new ArrayDeque<>(List.of(5)), new ArrayDeque<>(List.of(999, 1000)));
    final List<List<Integer>> outputs = List.of(new ArrayList<>(), new ArrayList<>());

    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> new Level(definitions, inputs, outputs));

    assertTrue(e.getMessage().contains("1000"), e.getMessage());
    assertTrue(e.getMessage().contains("column 1"), e.getMessage());
  }

  @Test
  void parseErrorsNameTheNodeTheyCameFrom() {
    final NodeDefinition[][] definitions = {
      {
        new NodeDefinition(NodeType.T21, List.of("MOV UP, DOWN")),
        new NodeDefinition(NodeType.T21, List.of("MOV UP, DOWN"))
      },
      {
        new NodeDefinition(NodeType.T21, List.of("MOV UP, DOWN")),
        new NodeDefinition(NodeType.T21, List.of("NEG", "MOVE UP, DOWN"))
      }
    };
    final List<Queue<Integer>> inputs = List.of(new ArrayDeque<>(), new ArrayDeque<>());
    final List<List<Integer>> outputs = List.of(new ArrayList<>(), new ArrayList<>());
    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> new Level(definitions, inputs, outputs));

    assertTrue(e.getMessage().contains("node (1, 1)"), e.getMessage());
    assertTrue(e.getMessage().contains("line 2"), e.getMessage());

    final ProgramParseException cause = assertInstanceOf(ProgramParseException.class, e.getCause());
    assertEquals(2, cause.line());
  }
}
