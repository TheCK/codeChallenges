package org.ck.tis100.core;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.IntFunction;
import org.ck.tis100.core.Instruction.*;
import org.ck.tis100.core.Operand.Destination;
import org.ck.tis100.core.Operand.Literal;
import org.ck.tis100.core.Operand.Special;

final class T21 implements Node {

  private static final List<Direction> ANY_ORDER =
      List.of(Direction.LEFT, Direction.RIGHT, Direction.UP, Direction.DOWN);

  private final Program program;
  private final Slot outgoing;
  private final Map<Direction, Slot> neighbours;
  private int acc = 0;
  private int bak = 0;
  private int ip = 0;

  private Direction lastDirection = null;

  T21(final Program program, final Slot outgoing, final Map<Direction, Slot> neighbours) {
    this.program = program;
    this.outgoing = outgoing;
    this.neighbours = Map.copyOf(neighbours);
  }

  @Override
  public NodeState step() {
    if (program.instructions().isEmpty()) {
      return NodeState.IDLE;
    }

    if (outgoing.busy()) {
      return NodeState.WRITE;
    }

    return execute();
  }

  private NodeState execute() {
    return switch (program.instructions().get(ip)) {
      case Mov(Operand src, Destination dst) -> withValue(src, value -> move(value, dst));
      case Add(Operand src) -> withValue(src, value -> finish(() -> setAcc(acc + value)));
      case Sub(Operand src) -> withValue(src, value -> finish(() -> setAcc(acc - value)));
      case Neg() -> finish(() -> setAcc(-acc));
      case Swp() ->
          finish(
              () -> {
                final int tmp = bak;
                bak = acc;
                setAcc(tmp);
              });
      case Sav() -> finish(() -> bak = acc);
      case Jmp(JumpKind kind, int target) -> {
        if (kind.isTakenWith(acc)) {
          ip = target;
        } else {
          advance();
        }
        yield NodeState.RUN;
      }
      case Jro(Operand src) ->
          withValue(
              src,
              offset -> {
                ip = Math.clamp(ip + offset, 0, program.instructions().size() - 1);
                return NodeState.RUN;
              });
    };
  }

  private NodeState withValue(final Operand src, final IntFunction<NodeState> then) {
    final OptionalInt value = readValue(src);
    return value.isPresent() ? then.apply(value.getAsInt()) : NodeState.READ;
  }

  private NodeState finish(final Runnable effect) {
    effect.run();
    advance();
    return NodeState.RUN;
  }

  private void advance() {
    ip = (ip + 1) % program.instructions().size();
  }

  private NodeState move(final int value, final Destination dst) {
    return switch (dst) {
      case Special.ACC -> finish(() -> setAcc(value));
      case Special.NIL -> finish(() -> {});
      case Direction direction -> write(() -> outgoing.offer(value, direction));
      // Once a write to ANY has been read, LAST points at the neighbour that read it.
      case Special.ANY -> write(() -> outgoing.offerToAny(value, reader -> lastDirection = reader));
      case Special.LAST -> move(value, last());
    };
  }

  private Destination last() {
    return lastDirection == null ? Special.NIL : lastDirection;
  }

  private NodeState write(final Runnable offer) {
    offer.run();
    advance();
    return NodeState.WRITE;
  }

  private void setAcc(final int value) {
    acc = Word.saturate(value);
  }

  private OptionalInt readValue(final Operand src) {
    return switch (src) {
      case Literal(int value) -> OptionalInt.of(value);
      case Special.ACC -> OptionalInt.of(acc);
      case Special.NIL -> OptionalInt.of(0);
      case Direction direction -> read(direction);
      case Special.ANY -> {
        for (final Direction direction : ANY_ORDER) {
          final OptionalInt read = read(direction);
          if (read.isPresent()) {
            lastDirection = direction;
            yield read;
          }
        }
        yield OptionalInt.empty();
      }
      case Special.LAST -> readValue(last());
    };
  }

  private OptionalInt read(final Direction direction) {
    final Slot neighbour = neighbours.get(direction);
    return neighbour == null ? OptionalInt.empty() : neighbour.takeFrom(direction);
  }

  @Override
  public boolean commit() {
    return outgoing.commit();
  }
}
