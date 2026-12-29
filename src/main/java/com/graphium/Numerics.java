package com.graphium;

import java.util.function.DoubleUnaryOperator;

public final class Numerics {
    private static double derivativeAt(DoubleUnaryOperator f, double x) {
        double h = 1e-6 * Math.max(1, Math.abs(x));
        return (f.applyAsDouble(x + h) - f.applyAsDouble(x - h)) / (2 * h);
    }

    public static double newton(DoubleUnaryOperator f, double x, double tol, int max, StringBuilder log) {
        for (int n = 0; n < max; n++) {
            double y = f.applyAsDouble(x);
            log.append(String.format("%3d  x=%.10f  f(x)=%.3e%n", n, x, y));
            if (Math.abs(y) < tol) return x;
            x -= y / derivativeAt(f, x);
            if (!Double.isFinite(x)) throw new ArithmeticException("Newton-Raphson diverged");
        }
        throw new ArithmeticException("No convergence in " + max + " iterations");
    }

    public static double bisection(DoubleUnaryOperator f, double a, double b, double tol, int max, StringBuilder log) {
        double fa = f.applyAsDouble(a), fb = f.applyAsDouble(b);
        if (fa == 0) return a;
        if (fb == 0) return b;
        if (!(fa * fb < 0)) throw new ArithmeticException("f(a) and f(b) need opposite signs");
        for (int n = 0; n < max; n++) {
            double m = (a + b) / 2, fm = f.applyAsDouble(m);
            log.append(String.format("%3d  x=%.10f  f(x)=%.3e%n", n, m, fm));
            if (!Double.isFinite(fm)) throw new ArithmeticException("Function undefined in interval");
            if (fm == 0 || Math.abs(b - a) / 2 < tol) return m;
            if (fa * fm < 0) b = m; else { a = m; fa = fm; }
        }
        throw new ArithmeticException("No convergence in " + max + " iterations");
    }

    public static double trapezoid(DoubleUnaryOperator f, double a, double b, int n) {
        double h = (b - a) / n, sum = (f.applyAsDouble(a) + f.applyAsDouble(b)) / 2;
        for (int i = 1; i < n; i++) sum += f.applyAsDouble(a + i * h);
        return finite(sum * h);
    }

    public static double simpson(DoubleUnaryOperator f, double a, double b, int n) {
        if (n % 2 != 0) n++;
        double h = (b - a) / n, sum = f.applyAsDouble(a) + f.applyAsDouble(b);
        for (int i = 1; i < n; i++) sum += (i % 2 == 0 ? 2 : 4) * f.applyAsDouble(a + i * h);
        return finite(sum * h / 3);
    }

    public static double derivative(DoubleUnaryOperator f, double x) { return finite(derivativeAt(f, x)); }

    private static double finite(double v) {
        if (!Double.isFinite(v)) throw new ArithmeticException("Result undefined (singularity in range?)");
        return v;
    }
}
