package dev.rippanda12.skyemi.data;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Small calculator for the EMI search bar: + - * x / % ^, parentheses, unary minus, "1,000" style commas
 * and SkyBlock shorthands after a number: k m b t (thousand … trillion), h (100), s (a stack, 64),
 * e (160, an enchanted item's worth of base items).
 */
public final class SkyMath {
    private static final MathContext MC = new MathContext(34, RoundingMode.HALF_EVEN);

    private final String s;
    private int pos;

    private SkyMath(String s) {
        this.s = s.replace(",", "").replaceAll("\\s+", "").toLowerCase(java.util.Locale.ROOT);
    }

    /** Value of {@code expr}; throws IllegalArgumentException (or ArithmeticException) when it can't be read. */
    public static BigDecimal eval(String expr) {
        SkyMath p = new SkyMath(expr);
        BigDecimal v = p.sum();
        if (p.pos != p.s.length()) throw new IllegalArgumentException("Unexpected '" + p.s.charAt(p.pos) + "'");
        return v;
    }

    private BigDecimal sum() {
        BigDecimal v = product();
        while (pos < s.length()) {
            char c = s.charAt(pos);
            if (c == '+') { pos++; v = v.add(product(), MC); }
            else if (c == '-') { pos++; v = v.subtract(product(), MC); }
            else break;
        }
        return v;
    }

    private BigDecimal product() {
        BigDecimal v = power();
        while (pos < s.length()) {
            char c = s.charAt(pos);
            if (c == '*' || c == 'x') { pos++; v = v.multiply(power(), MC); }
            else if (c == '/') { pos++; v = v.divide(power(), MC); }
            else if (c == '%') { pos++; v = v.remainder(power(), MC); }
            else break;
        }
        return v;
    }

    /** Right-associative; whole exponents only. */
    private BigDecimal power() {
        BigDecimal base = unary();
        if (pos < s.length() && s.charAt(pos) == '^') {
            pos++;
            BigDecimal exp = power();
            int n = exp.intValueExact();
            if (Math.abs(n) > 1000) throw new ArithmeticException("Exponent too large");
            return n >= 0 ? base.pow(n, MC) : BigDecimal.ONE.divide(base.pow(-n, MC), MC);
        }
        return base;
    }

    private BigDecimal unary() {
        if (pos < s.length() && s.charAt(pos) == '-') { pos++; return unary().negate(); }
        if (pos < s.length() && s.charAt(pos) == '+') { pos++; return unary(); }
        return atom();
    }

    private BigDecimal atom() {
        if (pos < s.length() && s.charAt(pos) == '(') {
            pos++;
            BigDecimal v = sum();
            if (pos >= s.length() || s.charAt(pos) != ')') throw new IllegalArgumentException("Missing ')'");
            pos++;
            return suffix(v);
        }
        int start = pos;
        while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) pos++;
        if (start == pos) throw new IllegalArgumentException("Expected a number");
        return suffix(new BigDecimal(s.substring(start, pos)));
    }

    private BigDecimal suffix(BigDecimal v) {
        while (pos < s.length()) {
            long mul = switch (s.charAt(pos)) {
                case 'k' -> 1_000L; case 'm' -> 1_000_000L; case 'b' -> 1_000_000_000L; case 't' -> 1_000_000_000_000L;
                case 'h' -> 100L; case 's' -> 64L; case 'e' -> 160L;
                default -> 0L;
            };
            if (mul == 0) break;
            pos++;
            v = v.multiply(BigDecimal.valueOf(mul), MC);
        }
        return v;
    }
}
