package com.graphium;

import java.util.Map;
import java.util.function.DoubleUnaryOperator;

/** Safe recursive-descent parser: + - * / ^ ( ) x pi e and common functions. */
public final class Expr {
    private static final Map<String, DoubleUnaryOperator> FUNCS = Map.of(
        "sin", Math::sin, "cos", Math::cos, "tan", Math::tan, "ln", Math::log,
        "log", Math::log10, "sqrt", Math::sqrt, "exp", Math::exp, "abs", Math::abs);
    private final String s;
    private int i;

    private Expr(String s) { this.s = s.replaceAll("\\s+", ""); }

    public static DoubleUnaryOperator parse(String text) {
        Expr p = new Expr(text);
        DoubleUnaryOperator f = p.sum();
        if (p.i < p.s.length()) throw p.error("Unexpected input (write 2*x, not 2x)");
        return f;
    }

    private IllegalArgumentException error(String m) {
        return new IllegalArgumentException(m + " at position " + (i + 1));
    }

    private boolean eat(char c) {
        if (i < s.length() && s.charAt(i) == c) { i++; return true; }
        return false;
    }

    private DoubleUnaryOperator sum() {
        DoubleUnaryOperator a = product();
        while (true) {
            DoubleUnaryOperator l = a;
            if (eat('+')) { var r = product(); a = x -> l.applyAsDouble(x) + r.applyAsDouble(x); }
            else if (eat('-')) { var r = product(); a = x -> l.applyAsDouble(x) - r.applyAsDouble(x); }
            else return a;
        }
    }

    private DoubleUnaryOperator product() {
        DoubleUnaryOperator a = unary();
        while (true) {
            DoubleUnaryOperator l = a;
            if (eat('*')) { var r = unary(); a = x -> l.applyAsDouble(x) * r.applyAsDouble(x); }
            else if (eat('/')) { var r = unary(); a = x -> l.applyAsDouble(x) / r.applyAsDouble(x); }
            else return a;
        }
    }

    private DoubleUnaryOperator unary() {
        if (eat('-')) { var v = unary(); return x -> -v.applyAsDouble(x); }
        DoubleUnaryOperator base = primary();
        if (!eat('^')) return base;
        var exp = unary();
        return x -> Math.pow(base.applyAsDouble(x), exp.applyAsDouble(x));
    }

    private DoubleUnaryOperator primary() {
        if (eat('(')) {
            var v = sum();
            if (!eat(')')) throw error("Missing )");
            return v;
        }
        int start = i;
        while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
        if (i > start) {
            try {
                double n = Double.parseDouble(s.substring(start, i));
                return x -> n;
            } catch (NumberFormatException e) { throw error("Bad number"); }
        }
        while (i < s.length() && Character.isLetter(s.charAt(i))) i++;
        String name = s.substring(start, i);
        if (name.equals("x")) return x -> x;
        if (name.equals("pi")) return x -> Math.PI;
        if (name.equals("e")) return x -> Math.E;
        var fn = FUNCS.get(name);
        if (fn == null || !eat('(')) throw error("Unknown name or missing value");
        var arg = sum();
        if (!eat(')')) throw error("Missing )");
        return x -> fn.applyAsDouble(arg.applyAsDouble(x));
    }
}
