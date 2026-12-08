package org.ck.tis100.core;

interface Node {
  NodeState step();

  boolean commit();
}
