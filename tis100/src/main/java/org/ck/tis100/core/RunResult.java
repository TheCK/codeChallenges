package org.ck.tis100.core;

import java.util.List;

public sealed interface RunResult {
  List<List<Integer>> outputs();

  record Completed(Score score, List<List<Integer>> outputs) implements RunResult {
    public Completed {
      outputs = copy(outputs);
    }
  }

  record Failed(Reason reason, int cycles, List<List<Integer>> outputs) implements RunResult {
    public Failed {
      outputs = copy(outputs);
    }

    public enum Reason {
      DEADLOCK,
      TIMEOUT
    }
  }

  private static List<List<Integer>> copy(final List<List<Integer>> outputs) {
    return outputs.stream().map(List::copyOf).toList();
  }
}
