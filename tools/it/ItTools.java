import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Small helpers for the test tooling, a single-file Java program the JDK runs without compiling (no other tools
 * needed):
 * <ul>
 *     <li>{@code json-string <file>}: prints the file's content as one JSON string literal (tools/it/stack.sh puts it
 *     into a wiremock stub);</li>
 *     <li>{@code normalise-body} (stdin): an HTTP error body on one line, for tools/it/compare-error-bodies.sh: JSON
 *     keys sorted, and values that change on every run (UUIDs, timestamps) replaced by placeholders; a body that is
 *     not JSON has its whitespace collapsed and is cut at 2,000 characters;</li>
 *     <li>{@code event-index <out>}: event name -> class, from the @Event annotations in listing-domain-event, one
 *     "name TAB class" line each, sorted (tools/fidelity/run-event-json-fidelity.sh). Run from the repository root.</li>
 * </ul>
 * JSON is written as Python's {@code json.dumps(sort_keys=True)} wrote it, which the earlier Python tools used:
 * ", " and ": " separators, non-ASCII escaped as \\uXXXX, integers as written and other numbers as Python floats
 * ({@code 3e5} -> {@code 300000.0}).
 */
public class ItTools {

    static final Pattern UUID = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    static final Pattern TIMESTAMP = Pattern.compile("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?(Z|[+-]\\d{2}:?\\d{2})?");
    static final Pattern EVENT = Pattern.compile("@Event\\(\"([^\"]+)\"\\)");

    public static void main(final String[] args) throws IOException {
        final String command = args.length > 0 ? args[0] : "";
        switch (command) {
            case "json-string" -> System.out.println(quote(Files.readString(Path.of(args[1]))));
            case "normalise-body" -> System.out.println(normaliseBody(new String(System.in.readAllBytes(), StandardCharsets.UTF_8)));
            case "event-index" -> eventIndex(Path.of(args[1]));
            default -> {
                System.err.println("usage: java tools/it/ItTools.java json-string <file> | normalise-body | event-index <out>");
                System.exit(2);
            }
        }
    }

    static String normaliseBody(final String raw) {
        if (raw.isBlank()) {
            return "(empty)";
        }
        try {
            return normalise(write(new Parser(raw).document()));
        } catch (final IllegalArgumentException notJson) {
            final String oneLine = normalise(String.join(" ", raw.strip().split("(?U)\\s+")));
            return oneLine.length() > 2000 ? oneLine.substring(0, 2000) : oneLine;
        }
    }

    static String normalise(final String text) {
        return TIMESTAMP.matcher(UUID.matcher(text).replaceAll("<uuid>")).replaceAll("<timestamp>");
    }

    static void eventIndex(final Path out) throws IOException {
        final List<String> lines = new ArrayList<>();
        for (final String base : List.of("listing-domain/listing-domain-event/src/generated/java", "listing-domain/listing-domain-event/src/main/java")) {
            final Path root = Path.of(base);
            try (Stream<Path> files = Files.walk(root)) {
                for (final Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                    final Matcher event = EVENT.matcher(Files.readString(file));
                    if (event.find()) {
                        final String rel = root.relativize(file).toString().replace('\\', '/');
                        lines.add(event.group(1) + "\t" + rel.substring(0, rel.length() - ".java".length()).replace('/', '.'));
                    }
                }
            }
        }
        lines.sort(null);
        Files.writeString(out, String.join("\n", lines) + "\n");
        System.out.println("index: " + lines.size() + " event classes");
    }

    // ---------------------------------------------------------------- JSON, as Python's json module wrote it

    /** A JSON string literal: ", \, control characters and every non-ASCII character escaped. */
    static String quote(final String text) {
        final StringBuilder out = new StringBuilder("\"");
        for (final char c : text.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                default -> {
                    if (c < 0x20 || c > 0x7e && c != 0x7f) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }

    /** A JSON number, written as Python's json module wrote it: an integer as written (-0 as 0), anything with a
     * fraction or exponent as Python's repr of the float. */
    record Number(String text) {
        String python() {
            if (!text.contains(".") && !text.contains("e") && !text.contains("E")) {
                return new java.math.BigInteger(text).toString();
            }
            final double d = Double.parseDouble(text);
            if (Double.isInfinite(d)) {
                return d > 0 ? "Infinity" : "-Infinity";
            }
            if (d == 0) {
                return (1 / d < 0) ? "-0.0" : "0.0";
            }
            // shortest digits that round-trip (as Python's repr), then Python's layout: plain for 1e-4 <= |d| < 1e16
            final java.math.BigDecimal shortest = new java.math.BigDecimal(Double.toString(d)).stripTrailingZeros();
            final int exponent = shortest.precision() - shortest.scale() - 1;
            if (exponent >= -4 && exponent < 16) {
                final String plain = shortest.toPlainString();
                return plain.contains(".") ? plain : plain + ".0";
            }
            final String digits = shortest.unscaledValue().abs().toString();
            final String mantissa = digits.length() == 1 ? digits : digits.charAt(0) + "." + digits.substring(1);
            return (d < 0 ? "-" : "") + mantissa + "e" + (exponent < 0 ? "-" : "+") + String.format("%02d", Math.abs(exponent));
        }
    }

    static String write(final Object value) {
        if (value instanceof Map<?, ?> map) {
            final List<String> members = new ArrayList<>();
            map.forEach((k, v) -> members.add(quote((String) k) + ": " + write(v)));
            return "{" + String.join(", ", members) + "}";
        }
        if (value instanceof List<?> list) {
            return "[" + String.join(", ", list.stream().map(ItTools::write).toList()) + "]";
        }
        if (value instanceof String s) {
            return quote(s);
        }
        if (value instanceof Number n) {
            return n.python();
        }
        return String.valueOf(value);   // true, false, null
    }

    /** A strict JSON parser; objects come back with their keys sorted. Throws IllegalArgumentException if not JSON. */
    static final class Parser {
        private final String text;
        private int at;

        Parser(final String text) {
            this.text = text;
        }

        Object document() {
            final Object value = value();
            skipSpace();
            if (at != text.length()) {
                throw new IllegalArgumentException("trailing text at " + at);
            }
            return value;
        }

        private Object value() {
            skipSpace();
            if (at >= text.length()) {
                throw new IllegalArgumentException("unexpected end");
            }
            final char c = text.charAt(at);
            return switch (c) {
                case '{' -> object();
                case '[' -> array();
                case '"' -> string();
                case 't' -> literal("true", Boolean.TRUE);
                case 'f' -> literal("false", Boolean.FALSE);
                case 'n' -> literal("null", null);
                default -> number();
            };
        }

        private Map<String, Object> object() {
            final Map<String, Object> members = new TreeMap<>();
            at++;
            skipSpace();
            if (peek('}')) {
                at++;
                return members;
            }
            while (true) {
                skipSpace();
                if (!peek('"')) {
                    throw new IllegalArgumentException("expected a key at " + at);
                }
                final String key = string();
                skipSpace();
                expect(':');
                members.put(key, value());
                skipSpace();
                if (peek(',')) {
                    at++;
                } else {
                    expect('}');
                    return members;
                }
            }
        }

        private List<Object> array() {
            final List<Object> items = new ArrayList<>();
            at++;
            skipSpace();
            if (peek(']')) {
                at++;
                return items;
            }
            while (true) {
                items.add(value());
                skipSpace();
                if (peek(',')) {
                    at++;
                } else {
                    expect(']');
                    return items;
                }
            }
        }

        private String string() {
            final StringBuilder out = new StringBuilder();
            at++;
            while (true) {
                if (at >= text.length()) {
                    throw new IllegalArgumentException("unterminated string");
                }
                final char c = text.charAt(at++);
                if (c == '"') {
                    return out.toString();
                }
                if (c < 0x20) {
                    throw new IllegalArgumentException("control character in string at " + at);
                }
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                if (at >= text.length()) {
                    throw new IllegalArgumentException("unterminated escape");
                }
                final char e = text.charAt(at++);
                switch (e) {
                    case '"', '\\', '/' -> out.append(e);
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'u' -> {
                        if (at + 4 > text.length()) {
                            throw new IllegalArgumentException("short \\u escape");
                        }
                        try {
                            out.append((char) Integer.parseInt(text.substring(at, at + 4), 16));
                        } catch (final NumberFormatException bad) {
                            throw new IllegalArgumentException("bad \\u escape", bad);
                        }
                        at += 4;
                    }
                    default -> throw new IllegalArgumentException("bad escape at " + at);
                }
            }
        }

        private Number number() {
            final Matcher m = Pattern.compile("-?(0|[1-9]\\d*)(\\.\\d+)?([eE][+-]?\\d+)?").matcher(text).region(at, text.length());
            if (!m.lookingAt() || m.end() == at) {
                throw new IllegalArgumentException("unexpected character at " + at);
            }
            at = m.end();
            return new Number(m.group());
        }

        private Object literal(final String word, final Object value) {
            if (!text.startsWith(word, at)) {
                throw new IllegalArgumentException("unexpected character at " + at);
            }
            at += word.length();
            return value;
        }

        private void skipSpace() {
            while (at < text.length() && " \t\n\r".indexOf(text.charAt(at)) >= 0) {
                at++;
            }
        }

        private boolean peek(final char c) {
            return at < text.length() && text.charAt(at) == c;
        }

        private void expect(final char c) {
            if (!peek(c)) {
                throw new IllegalArgumentException("expected '" + c + "' at " + at);
            }
            at++;
        }
    }
}
