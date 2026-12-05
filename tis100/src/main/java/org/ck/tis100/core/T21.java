package org.ck.tis100.core;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import org.ck.tis100.core.Instruction.*;
import org.ck.tis100.core.Operand.Destination;
import org.ck.tis100.core.Operand.Literal;
import org.ck.tis100.core.Operand.Special;

public class T21 extends Node {

  private static final List<Direction> ANY_ORDER =
      List.of(Direction.LEFT, Direction.RIGHT, Direction.UP, Direction.DOWN);

  private final Program program;
  private final Map<Direction, Port> ports;
  private int acc = 0;
  private int bak = 0;
  private Direction lastPort = null;
  private int ip = 0;
  private boolean waitingForRead;

  public T21(final Program program, final Map<Direction, Port> ports) {
    this.program = program;
    this.ports = ports;
  }

  @Override
  public NodeState step(final int cycle) {
    if (program.instructions().isEmpty()) {
      return NodeState.IDLE;
    }

    if (waitingForRead) {
      return NodeState.WRITE;
    }

    return execute(cycle);
  }

  private NodeState execute(final int cycle) {
    return switch (program.instructions().get(ip)) {
      case Mov(Operand src, Destination dst) -> move(src, dst, value -> value, cycle);
      case Add(Operand src) -> move(src, Special.ACC, value -> acc + value, cycle);
      case Sub(Operand src) -> move(src, Special.ACC, value -> acc - value, cycle);
      case Neg() -> {
        setAcc(-acc);
        advance();
        yield NodeState.RUN;
      }
      case Swp() -> {
        final int tmp = bak;
        bak = acc;
        setAcc(tmp);
        advance();
        yield NodeState.RUN;
      }
      case Sav() -> {
        bak = acc;
        advance();
        yield NodeState.RUN;
      }
      case Jmp(JumpKind kind, int target) -> {
        if (kind.isTakenWith(acc)) {
          ip = target;
        } else {
          advance();
        }
        yield NodeState.RUN;
      }
      case Jro(Operand src) -> jumpRelative(src, cycle);
    };
  }

  private NodeState jumpRelative(final Operand src, final int cycle) {
    final Optional<Readable> read = readValue(src, cycle);
    if (read.isEmpty()) {
      return NodeState.READ;
    }

    read.get().confirmRead().run();
    ip = Math.clamp(ip + read.get().value(), 0, program.instructions().size() - 1);
    return NodeState.RUN;
  }

  private void advance() {
    ip = (ip + 1) % program.instructions().size();
  }

  private NodeState move(
      final Operand src, final Destination dst, final IntUnaryOperator transform, final int cycle) {
    final Optional<Readable> read = readValue(src, cycle);
    if (read.isEmpty()) {
      return NodeState.READ;
    }

    final Write write = writeValue(dst, transform.applyAsInt(read.get().value()), cycle);
    if (write == Write.BLOCKED) {
      return NodeState.WRITE;
    }

    read.get().confirmRead().run();
    advance();
    // A value placed in a port keeps the node in WRITE until it is picked up.
    return write == Write.PLACED ? NodeState.WRITE : NodeState.RUN;
  }

  private enum Write {
    STORED,
    PLACED,
    BLOCKED
  }

  private Write writeValue(final Destination dst, final int value, final int cycle) {
    return switch (dst) {
      case Special.ACC -> {
        setAcc(value);
        yield Write.STORED;
      }
      case Special.NIL -> Write.STORED;
      case Direction direction -> writePort(direction, value, cycle);
      case Special.ANY -> {
        // TODO: this is broken
        for (final Direction port : ANY_ORDER) {
          if (writePort(port, value, cycle) == Write.PLACED) {
            lastPort = port;
            yield Write.PLACED;
          }
        }
        yield Write.BLOCKED;
      }
      case Special.LAST -> writePort(requireLastPort(), value, cycle);
    };
  }

  private void setAcc(final int value) {
    acc = Word.saturate(value);
  }

  private Write writePort(final Direction direction, final int value, final int cycle) {
    final Port port = ports.get(direction);
    if (port != null && port.write(value, cycle, this::resetWaitingForRead)) {
      waitingForRead = true;
      return Write.PLACED;
    }

    return Write.BLOCKED;
  }

  private void resetWaitingForRead() {
    waitingForRead = false;
  }

  private Optional<Readable> readValue(final Operand src, final int cycle) {
    return switch (src) {
      case Literal(int value) -> constant(value);
      case Special.ACC -> constant(acc);
      case Special.NIL -> constant(0);
      case Direction direction -> readPort(direction, cycle);
      case Special.ANY -> {
        for (final Direction port : ANY_ORDER) {
          final Optional<Readable> read = readPort(port, cycle);
          if (read.isPresent()) {
            lastPort = port;
            yield read;
          }
        }
        yield Optional.empty();
      }
      case Special.LAST -> readPort(requireLastPort(), cycle);
    };
  }

  private Optional<Readable> readPort(final Direction direction, final int cycle) {
    final Port port = ports.get(direction);
    return port == null ? Optional.empty() : port.getReadable(cycle);
  }

  private static Optional<Readable> constant(final int value) {
    return Optional.of(new Readable(value, () -> {}));
  }

  private Direction requireLastPort() {
    if (lastPort == null) {
      throw new IllegalStateException();
    }
    return lastPort;
  }
}
