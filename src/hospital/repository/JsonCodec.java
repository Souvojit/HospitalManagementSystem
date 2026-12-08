package hospital.repository;

import java.util.*;

/** Lightweight zero-dependency JSON codec for arrays of flat key-value objects. */
public final class JsonCodec {
    private JsonCodec() {}

    /** Serializes a list of ordered field maps into a formatted JSON array string. */
    public static String toJsonArray(List<Map<String, Object>> items) {
        if (items.isEmpty()) return "[]\n";
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < items.size(); i++) {
            appendObject(sb, items.get(i));
            if (i < items.size() - 1) sb.append(",");
            sb.append("\n");
        }
        return sb.append("]\n").toString();
    }

    /** Parses a JSON array of flat objects into a list of string-valued field maps. */
    public static List<Map<String, String>> parseObjectArray(String json) {
        if (json == null || json.isBlank()) return List.of();
        return new Parser(json).parseArray();
    }

    private static void appendObject(StringBuilder sb, Map<String, Object> map) {
        sb.append("  {\n");
        int idx = 0;
        int size = map.size();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            sb.append("    \"").append(escape(entry.getKey())).append("\": ");
            Object v = entry.getValue();
            if (v instanceof Number || v instanceof Boolean) {
                sb.append(v);
            } else if (v == null) {
                sb.append("null");
            } else {
                sb.append("\"").append(escape(v.toString())).append("\"");
            }
            if (++idx < size) sb.append(",");
            sb.append("\n");
        }
        sb.append("  }");
    }

    private static String escape(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20) sb.append(String.format("\\u%04x", (int) ch));
                    else sb.append(ch);
                }
            }
        }
        return sb.toString();
    }

    private static final class Parser {
        private final String src;
        private int pos;

        Parser(String src) { this.src = src; }

        List<Map<String, String>> parseArray() {
            List<Map<String, String>> list = new ArrayList<>();
            skipWhitespace();
            expect('[');
            skipWhitespace();
            if (peek(']')) { pos++; return list; }
            while (true) {
                list.add(parseObject());
                skipWhitespace();
                if (peek(',')) { pos++; continue; }
                expect(']');
                return list;
            }
        }

        private Map<String, String> parseObject() {
            Map<String, String> map = new LinkedHashMap<>();
            skipWhitespace();
            expect('{');
            skipWhitespace();
            if (peek('}')) { pos++; return map; }
            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                skipWhitespace();
                String val = parsePrimitiveOrString();
                map.put(key, val);
                skipWhitespace();
                if (peek(',')) { pos++; continue; }
                expect('}');
                return map;
            }
        }

        private String parsePrimitiveOrString() {
            if (pos < src.length() && src.charAt(pos) == '"') return parseString();
            int start = pos;
            while (pos < src.length()) {
                char ch = src.charAt(pos);
                if (ch == ',' || ch == '}' || ch == ']' || Character.isWhitespace(ch)) break;
                pos++;
            }
            if (pos == start) throw new IllegalStateException("Unexpected token at index " + pos);
            String raw = src.substring(start, pos);
            return "null".equals(raw) ? null : raw;
        }

        private String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < src.length()) {
                char ch = src.charAt(pos++);
                if (ch == '"') return sb.toString();
                if (ch == '\\') sb.append(parseEscape());
                else sb.append(ch);
            }
            throw new IllegalStateException("Unterminated JSON string.");
        }

        private char parseEscape() {
            if (pos >= src.length()) throw new IllegalStateException("Incomplete escape sequence.");
            char esc = src.charAt(pos++);
            return switch (esc) {
                case '"', '\\', '/' -> esc;
                case 'b' -> '\b';
                case 'f' -> '\f';
                case 'n' -> '\n';
                case 'r' -> '\r';
                case 't' -> '\t';
                case 'u' -> {
                    if (pos + 4 > src.length()) throw new IllegalStateException("Invalid unicode escape.");
                    String hex = src.substring(pos, pos + 4);
                    pos += 4;
                    yield (char) Integer.parseInt(hex, 16);
                }
                default -> throw new IllegalStateException("Unsupported escape: \\" + esc);
            };
        }

        private void skipWhitespace() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++;
        }

        private boolean peek(char expected) {
            return pos < src.length() && src.charAt(pos) == expected;
        }

        private void expect(char expected) {
            if (pos >= src.length() || src.charAt(pos) != expected) {
                throw new IllegalStateException("Expected '" + expected + "' at index " + pos);
            }
            pos++;
        }
    }
}
