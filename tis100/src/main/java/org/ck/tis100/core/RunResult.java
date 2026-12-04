package org.ck.tis100.core;

import java.util.List;

public record RunResult(Score score, List<List<Integer>> outputs) {
  public RunResult {
    outputs = outputs.stream().map(List::copyOf).toList();
  }
}
