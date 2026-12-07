package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class PortTest {

  @Test
  void anOfferedValueIsOnlyReadableAfterTheCommit() {
    final Port port = new Port();

    port.offer(42);
    assertEquals(OptionalInt.empty(), port.take());

    port.commit();

    assertEquals(OptionalInt.of(42), port.take());
  }

  @Test
  void aBusyPortRefusesAnotherValue() {
    final Port port = new Port();
    port.offer(42);

    assertThrows(IllegalStateException.class, () -> port.offer(7));
  }

  @Test
  void aValueIsTakenOnce() {
    final Port port = new Port();
    port.offer(42);
    port.commit();

    assertEquals(OptionalInt.of(42), port.take());
    assertEquals(OptionalInt.empty(), port.take());
  }

  @Test
  void aPortStaysBusyUntilTheCommitAfterItsValueIsTaken() {
    final Port port = new Port();
    assertFalse(port.busy(), "empty");
    port.offer(42);
    assertTrue(port.busy(), "offered");
    port.commit();
    assertTrue(port.busy(), "readable");
    port.take();

    assertTrue(port.busy(), "taken in this cycle: the writer is only released next cycle");

    port.commit();

    assertFalse(port.busy());
  }

  @Test
  void theCommitReportsWhetherAValueMoved() {
    final Port port = new Port();

    assertFalse(port.commit(), "nothing offered");
    port.offer(42);
    assertTrue(port.commit(), "offered value became readable");
    assertFalse(port.commit(), "value waits to be read");
    port.take();
    assertTrue(port.commit(), "taken value left the port");
  }
}
