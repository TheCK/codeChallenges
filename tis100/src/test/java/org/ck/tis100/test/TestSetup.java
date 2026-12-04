package org.ck.tis100.test;

import java.util.List;

/** One test case of a puzzle: its inputs and expected outputs, in puzzle order. */
public record TestSetup(List<List<Integer>> inputs, List<List<Integer>> expectedOutputs) {}
