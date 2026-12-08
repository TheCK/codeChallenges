package org.ck.tis100.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class SlotTest {
  @Test
  void anOfferedValueIsOnlyReadableAfterTheCommit() {
    final Slot slot = new Slot();

    slot.offer(42, Direction.DOWN);
    assertEquals(OptionalInt.empty(), slot.takeFrom(Direction.UP));

    slot.commit();

    assertEquals(OptionalInt.of(42), slot.takeFrom(Direction.UP));
  }

  @Test
  void aBusySlotRefusesAnotherValue() {
    final Slot slot = new Slot();
    slot.offer(42, Direction.DOWN);

    assertThrows(IllegalStateException.class, () -> slot.offer(7, Direction.DOWN));
  }

  @Test
  void aValueIsTakenOnce() {
    final Slot slot = new Slot();
    slot.offer(42, Direction.DOWN);
    slot.commit();

    assertEquals(OptionalInt.of(42), slot.takeFrom(Direction.UP));
    assertEquals(OptionalInt.empty(), slot.takeFrom(Direction.UP));
  }

  @Test
  void aSlotStaysBusyUntilTheCommitAfterItsValueIsTaken() {
    final Slot slot = new Slot();
    assertFalse(slot.busy(), "empty");
    slot.offer(42, Direction.DOWN);
    assertTrue(slot.busy(), "offered");
    slot.commit();
    assertTrue(slot.busy(), "readable");
    slot.takeFrom(Direction.UP);

    assertTrue(slot.busy(), "taken in this cycle: the writer is only released next cycle");

    slot.commit();

    assertFalse(slot.busy());
  }

  @Test
  void theCommitReportsWhetherAValueMoved() {
    final Slot slot = new Slot();

    assertFalse(slot.commit(), "nothing offered");
    slot.offer(42, Direction.DOWN);
    assertTrue(slot.commit(), "offered value became readable");
    assertFalse(slot.commit(), "value waits to be read");
    slot.takeFrom(Direction.UP);
    assertTrue(slot.commit(), "taken value left the slot");
  }

  @Test
  void aReadIsNamedFromTheReadersSide() {
    final Slot slot = new Slot();
    slot.offer(42, Direction.DOWN);
    slot.commit();

    assertEquals(
        OptionalInt.empty(),
        slot.takeFrom(Direction.DOWN),
        "the reader above sees the writer DOWN");
    assertEquals(
        OptionalInt.of(42), slot.takeFrom(Direction.UP), "the reader below sees the writer UP");
  }

  @Test
  void aValueIsOnlyReadableByTheNeighbourItIsOfferedTo() {
    final Slot slot = new Slot();
    slot.offer(42, Direction.LEFT);
    slot.commit();

    assertEquals(OptionalInt.empty(), slot.takeFrom(Direction.LEFT), "the neighbour on the right");
    assertEquals(OptionalInt.of(42), slot.takeFrom(Direction.RIGHT), "the neighbour on the left");
  }

  @Test
  void aValueOfferedToAnyGoesToTheFirstReaderOnly() {
    final Slot slot = new Slot();
    slot.offerToAny(42, _ -> {});
    slot.commit();

    assertEquals(OptionalInt.of(42), slot.takeFrom(Direction.LEFT), "the neighbour on the right");
    assertEquals(OptionalInt.empty(), slot.takeFrom(Direction.RIGHT), "the neighbour on the left");
  }

  @Test
  void aWriteToAnyLearnsWhoTookItAtTheCommitAfterTheTake() {
    final Slot slot = new Slot();
    final List<Direction> reported = new ArrayList<>();

    slot.offerToAny(42, reported::add);
    slot.commit();
    slot.takeFrom(Direction.UP);
    assertEquals(List.of(), reported, "taken, not yet committed");

    slot.commit();
    slot.commit();

    assertEquals(List.of(Direction.DOWN), reported, "the writer learns where the reader sits");
  }

  @Test
  void aValueOfferedToAnyIsReadableFromEverySide() {
    for (final Direction side : Direction.values()) {
      final Slot slot = new Slot();
      final List<Direction> reported = new ArrayList<>();
      slot.offerToAny(42, reported::add);
      slot.commit();

      assertEquals(OptionalInt.of(42), slot.takeFrom(side), side.name());
      slot.commit();
      assertEquals(List.of(side.opposite()), reported, side.name());
    }
  }

  @Test
  void aBusySlotRefusesAnOfferToAny() {
    final Slot slot = new Slot();
    slot.offer(42, Direction.DOWN);

    assertThrows(IllegalStateException.class, () -> slot.offerToAny(7, _ -> {}));
  }
}
