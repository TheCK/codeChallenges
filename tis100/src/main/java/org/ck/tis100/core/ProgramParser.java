package org.ck.tis100.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.ck.tis100.core.Instruction.*;
import org.ck.tis100.core.Operand.Destination;
import org.ck.tis100.core.Operand.Literal;
import org.ck.tis100.core.Operand.Special;

public final class ProgramParser {
  private static final Pattern LITERAL = Pattern.compile("[+-]?\\d+");
  private static final Map<String, Destination> NAMED_OPERANDS = namedOperands();

  private ProgramParser() {}

  public static Program parse(final List<String> lines) {
    final Map<String, Integer> labels = new HashMap<>();
    final List<SourceLine> code = new ArrayList<>();

    for (int i = 0; i < lines.size(); ++i) {
      final SourceLine line = SourceLine.of(i + 1, lines.get(i));

      if (line.label() != null) {
        try {
          declareLabel(labels, line.label(), code.size());
        } catch (InvalidLine e) {
          throw line.error(e);
        }
      }
      if (!line.body().isEmpty()) {
        code.add(line);
      }
    }

    labels.replaceAll((_, target) -> target == code.size() ? 0 : target);

    final List<Instruction> instructions = new ArrayList<>();
    for (final SourceLine line : code) {
      try {
        instructions.add(instruction(line.body().split("[,\\s]+"), labels));
      } catch (InvalidLine e) {
        throw line.error(e);
      }
    }
    return new Program(instructions);
  }

  private static void declareLabel(
      final Map<String, Integer> labels, final String label, final int target) {
    if (label.isEmpty()) {
      throw new InvalidLine("empty label");
    }
    if (labels.putIfAbsent(label, target) != null) {
      throw new InvalidLine("duplicate label " + label);
    }
  }

  private static Instruction instruction(final String[] tokens, final Map<String, Integer> labels) {
    final String opcode = tokens[0];
    return switch (opcode) {
      case "MOV" -> {
        expectOperands(tokens, 2);
        yield new Mov(source(tokens[1]), destination(tokens[2]));
      }
      case "ADD" -> new Add(source(single(tokens)));
      case "SUB" -> new Sub(source(single(tokens)));
      case "JRO" -> new Jro(source(single(tokens)));
      case "JMP", "JEZ", "JNZ", "JGZ", "JLZ" ->
          new Jmp(JumpKind.valueOf(opcode), target(single(tokens), labels));
      case "NEG" -> none(tokens, new Neg());
      case "SWP" -> none(tokens, new Swp());
      case "SAV" -> none(tokens, new Sav());
      case "NOP" -> none(tokens, new Add(Special.NIL));
      default -> throw new InvalidLine("unknown opcode " + opcode);
    };
  }

  private static String single(final String[] tokens) {
    expectOperands(tokens, 1);
    return tokens[1];
  }

  private static Instruction none(final String[] tokens, final Instruction instruction) {
    expectOperands(tokens, 0);
    return instruction;
  }

  private static void expectOperands(final String[] tokens, final int expected) {
    final int actual = tokens.length - 1;
    if (actual != expected) {
      throw new InvalidLine(
          "%s takes %d operand(s), got %d".formatted(tokens[0], expected, actual));
    }
  }

  private static int target(final String label, final Map<String, Integer> labels) {
    final Integer target = labels.get(label);
    if (target == null) {
      throw new InvalidLine("unknown label " + label);
    }
    return target;
  }

  private static Operand source(final String token) {
    if (token.equals("BAK")) {
      throw new InvalidLine("BAK cannot be used as an operand");
    }

    if (LITERAL.matcher(token).matches()) {
      try {
        return new Literal(Integer.parseInt(token));
      } catch (IllegalArgumentException _) {
        throw new InvalidLine("literal " + token + " is out of range");
      }
    }

    final Destination named = NAMED_OPERANDS.get(token);
    if (named == null) {
      throw new InvalidLine("unknown operand " + token);
    }
    return named;
  }

  private static Destination destination(final String token) {
    return switch (source(token)) {
      case Destination destination -> destination;
      case Literal _ -> throw new InvalidLine("literal " + token + " is not a destination");
    };
  }

  private static String stripComment(final String line) {
    final int hash = line.indexOf('#');
    return hash < 0 ? line : line.substring(0, hash);
  }

  private static Map<String, Destination> namedOperands() {
    final Map<String, Destination> operands = new HashMap<>();

    for (final Special special : Special.values()) {
      operands.put(special.name(), special);
    }

    for (final Direction direction : Direction.values()) {
      operands.put(direction.name(), direction);
    }

    return Map.copyOf(operands);
  }

  private record SourceLine(int number, String source, String label, String body) {
    static SourceLine of(final int number, final String source) {
      final String code = stripComment(source).toUpperCase(Locale.ROOT).trim();

      final int colon = code.indexOf(':');
      if (colon < 0) {
        return new SourceLine(number, source, null, code);
      }

      return new SourceLine(
          number, source, code.substring(0, colon).trim(), code.substring(colon + 1).trim());
    }

    ProgramParseException error(final InvalidLine cause) {
      return new ProgramParseException(number, source, cause.getMessage());
    }
  }

  private static final class InvalidLine extends RuntimeException {
    InvalidLine(final String reason) {
      super(reason);
    }
  }
}
