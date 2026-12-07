package org.ck.tis100.core;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntFunction;
import org.ck.tis100.core.Instruction.*;
import org.ck.tis100.core.Operand.Destination;
import org.ck.tis100.core.Operand.Literal;
import org.ck.tis100.core.Operand.Special;

final class T21 implements Node {

  private static final List<Direction> ANY_ORDER =
      List.of(Direction.LEFT, Direction.RIGHT, Direction.UP, Direction.DOWN);

  private final Program program;
  private final Set<Direction> neighbours;
  private final Map<Direction, Port> inbound;
  private final Map<Direction, Port> outbound;
  private int acc = 0;
  private int bak = 0;
  private Direction lastPort = null;
  private int ip = 0;

  private Port written;

  T21(
      final Program program,
      final Map<Direction, Port> inbound,
      final Map<Direction, Port> outbound) {
    this.program = program;
    this.neighbours = Set.copyOf(outbound.keySet());
    this.inbound = withDeadEnds(inbound);
    this.outbound = withDeadEnds(outbound);
  }

  private static Map<Direction, Port> withDeadEnds(final Map<Direction, Port> ports) {
    final Map<Direction, Port> all = new EnumMap<>(Direction.class);
    all.putAll(ports);
    for (final Direction direction : Direction.values()) {
      all.putIfAbsent(direction, new Port());
    }
    return all;
  }

  @Override
  public NodeState step() {
    if (program.instructions().isEmpty()) {
      return NodeState.IDLE;
    }

    if (written != null && written.busy()) {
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
      case Direction direction -> write(value, outbound.get(direction));
      case Special.LAST -> write(value, outbound.get(requireLastPort()));
      case Special.ANY -> {
        // The manual sends the value to whichever neighbour reads first; for now it goes to the
        // first neighbour's port.
        for (final Direction direction : ANY_ORDER) {
          if (neighbours.contains(direction)) {
            lastPort = direction;
            yield write(value, outbound.get(direction));
          }
        }
        // Without neighbours every port is a dead end.
        yield write(value, outbound.get(ANY_ORDER.getFirst()));
      }
    };
  }

  private NodeState write(final int value, final Port port) {
    written = port;
    written.offer(value);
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
      case Direction direction -> inbound.get(direction).take();
      case Special.ANY -> {
        for (final Direction port : ANY_ORDER) {
          final OptionalInt read = inbound.get(port).take();
          if (read.isPresent()) {
            lastPort = port;
            yield read;
          }
        }
        yield OptionalInt.empty();
      }
      case Special.LAST -> inbound.get(requireLastPort()).take();
    };
  }

  private Direction requireLastPort() {
    if (lastPort == null) {
      throw new IllegalStateException();
    }
    return lastPort;
  }
}
