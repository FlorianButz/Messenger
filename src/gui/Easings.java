package gui;

import java.util.function.DoubleUnaryOperator;

public class Easings {
	public static DoubleUnaryOperator cubicBezier(double x1, double y1, double x2, double y2) {
        // Precompute polynomial coefficients for x(t) and y(t)
        final double ax = 3.0 * x1 - 3.0 * x2 + 1.0;
        final double bx = 3.0 * x2 - 6.0 * x1;
        final double cx = 3.0 * x1;

        final double ay = 3.0 * y1 - 3.0 * y2 + 1.0;
        final double by = 3.0 * y2 - 6.0 * y1;
        final double cy = 3.0 * y1;

        // Evaluate cubic bezier x(t)
        DoubleUnaryOperator sampleCurveX = (t) -> ((ax * t + bx) * t + cx) * t;
        // Evaluate derivative of x(t)
        DoubleUnaryOperator sampleCurveXDerivative = (t) -> (3.0 * ax * t + 2.0 * bx) * t + cx;

        // Evaluate y(t)
        DoubleUnaryOperator sampleCurveY = (t) -> ((ay * t + by) * t + cy) * t;

        // Given x in [0,1], find t so that sampleCurveX(t) ~= x.
        // Uses Newton-Raphson with fallback to binary subdivision.
        java.util.function.DoubleUnaryOperator solveTForX = (x) -> {
            // first try a few Newton-Raphson iterations from x initial guess
            double t = x; // reasonable initial guess
            for (int i = 0; i < 8; i++) {
                double xAtT = sampleCurveX.applyAsDouble(t) - x;
                double d = sampleCurveXDerivative.applyAsDouble(t);
                if (Math.abs(xAtT) < 1e-7) return t;
                if (Math.abs(d) < 1e-6) break;
                t -= xAtT / d;
            }
            // If NR didn't converge, fall back to binary search
            double t0 = 0.0;
            double t1 = 1.0;
            t = x;
            for (int i = 0; i < 30; i++) {
                double xAtT = sampleCurveX.applyAsDouble(t);
                if (Math.abs(xAtT - x) < 1e-7) return t;
                if (x > xAtT) t0 = t;
                else t1 = t;
                t = (t0 + t1) * 0.5;
            }
            return t;
        };

        // final easing function: given time (x) in [0,1] return y in [0,1]
        return (time) -> {
            if (time <= 0.0) return 0.0;
            if (time >= 1.0) return 1.0;
            double t = solveTForX.applyAsDouble(time);
            double y = sampleCurveY.applyAsDouble(t);
            // clamp to [0,1] for floating point safety
            if (y < 0.0) return 0.0;
            if (y > 1.0) return 1.0;
            return y;
        };
    }

    /** Convenience parser for strings like "cubic-bezier(0.25,0.1,0.25,1.0)" */
    public static DoubleUnaryOperator cubicBezier(String css) {
        String inside = css.trim()
            .replace("cubic-bezier(", "")
            .replace(")", "")
            .trim();
        String[] parts = inside.split("\\s*,\\s*");
        if (parts.length != 4) throw new IllegalArgumentException("Expected 4 numbers");
        double x1 = Double.parseDouble(parts[0]);
        double y1 = Double.parseDouble(parts[1]);
        double x2 = Double.parseDouble(parts[2]);
        double y2 = Double.parseDouble(parts[3]);
        return cubicBezier(x1, y1, x2, y2);
    }
}
