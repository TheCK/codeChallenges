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
  private int lastStep = 0;
  private boolean waitingForRead;

  public T21(final Program program, final Map<Direction, Port> ports) {
    this.program = program;
    this.ports = ports;
  }

  @Override
  public boolean step(final int currentStep) {
    if (lastStep >= currentStep) {
      return true;
    }

    final List<Instruction> instructions = program.instructions();
    if (instructions.isEmpty()) {
      return false;
    }

    if (waitingForRead) {
      return false;
    }

    final boolean continueStep =
        switch (instructions.get(ip)) {
          case Mov(Operand src, Destination dst) -> move(src, dst, value -> value, currentStep);
          case Add(Operand src) -> move(src, Special.ACC, value -> acc + value, currentStep);
          case Sub(Operand src) -> move(src, Special.ACC, value -> acc - value, currentStep);
          case Neg() -> {
            setAcc(-acc);
            yield true;
          }
          case Swp() -> {
            final int tmp = bak;
            bak = acc;
            setAcc(tmp);
            yield true;
          }
          case Sav() -> {
            bak = acc;
            yield true;
          }
          case Jmp(JumpKind kind, int target) -> {
            if (!kind.isTakenWith(acc)) {
              yield true;
            }
            ip = target;
            yield false;
          }
          case Jro(Operand src) -> {
            readValue(src, currentStep)
                .ifPresent(
                    read -> {
                      ip = Math.clamp((long) ip + read.value(), 0, instructions.size() - 1);
                      read.confirmRead().run();
                    });
            yield false;
          }
        };

    if (continueStep) {
      lastStep = currentStep;
      ip = (ip + 1) % instructions.size();
    }

    return continueStep;
  }

  private boolean move(
      final Operand src,
      final Destination dst,
      final IntUnaryOperator transform,
      final int currentStep) {
    final Optional<Readable> read = readValue(src, currentStep);

    if (read.isEmpty() || !writeValue(dst, transform.applyAsInt(read.get().value()), currentStep)) {
      return false;
    }

    read.get().confirmRead().run();
    return true;
  }

  private boolean writeValue(final Destination dst, final int value, final int currentStep) {
    return switch (dst) {
      case Special.ACC -> {
        setAcc(value);
        yield true;
      }
      case Special.NIL -> true;
      case Direction direction -> writePort(direction, value, currentStep);
      case Special.ANY -> {
        // TODO: this is broken
        for (final Direction port : ANY_ORDER) {
          if (writePort(port, value, currentStep)) {
            lastPort = port;
            yield true;
          }
        }
        yield false;
      }
      case Special.LAST -> writePort(requireLastPort(), value, currentStep);
    };
  }

  private void setAcc(final int value) {
    acc = value;
  }

  private boolean writePort(final Direction direction, final int value, final int currentStep) {
    final Port port = ports.get(direction);
    if (port != null && port.write(value, currentStep, this::resetWaitingForRead)) {
      waitingForRead = true;
      return true;
    }

    return false;
  }

  private void resetWaitingForRead() {
    waitingForRead = false;
  }

  private Optional<Readable> readValue(final Operand src, final int currentStep) {
    return switch (src) {
      case Literal(int value) -> constant(value);
      case Special.ACC -> constant(acc);
      case Special.NIL -> constant(0);
      case Direction direction -> readPort(direction, currentStep);
      case Special.ANY -> {
        for (final Direction port : ANY_ORDER) {
          final Optional<Readable> read = readPort(port, currentStep);
          if (read.isPresent()) {
            lastPort = port;
            yield read;
          }
        }
        yield Optional.empty();
      }
      case Special.LAST -> readPort(requireLastPort(), currentStep);
    };
  }

  private Optional<Readable> readPort(final Direction direction, final int currentStep) {
    final Port port = ports.get(direction);
    return port == null ? Optional.empty() : port.getReadable(currentStep);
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
