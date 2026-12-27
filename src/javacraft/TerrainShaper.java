package javacraft;

/**
 * 1.18–1.21.1 Cubic-Hermite Terrain Shaper (offset, factor, jaggedness) driven by
 * Continentalness (C), Erosion (E), and Peaks & Valleys (PV).
 */
public final class TerrainShaper {
    private TerrainShaper() {}

    public static final class CubicSpline {
        private final double[] loc, val, deriv;

        CubicSpline(double[] loc, double[] val, double[] deriv) {
            this.loc = loc;
            this.val = val;
            this.deriv = deriv;
        }

        public double sample(double x) {
            int n = loc.length;
            if (x <= loc[0]) return val[0] + deriv[0] * Math.max(-0.5, x - loc[0]);
            if (x >= loc[n - 1]) return val[n - 1] + deriv[n - 1] * Math.min(0.5, x - loc[n - 1]);
            int hi = 1;
            while (hi < n - 1 && loc[hi] < x) hi++;
            int lo = hi - 1;
            double dx = loc[hi] - loc[lo];
            double t = (x - loc[lo]) / dx;
            double t2 = t * t, t3 = t2 * t;
            double h00 = 2 * t3 - 3 * t2 + 1;
            double h10 = t3 - 2 * t2 + t;
            double h01 = -2 * t3 + 3 * t2;
            double h11 = t3 - t2;
            return h00 * val[lo] + h10 * dx * deriv[lo] + h01 * val[hi] + h11 * dx * deriv[hi];
        }
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double smoothstep(double e0, double e1, double x) {
        double t = clamp((x - e0) / (e1 - e0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static final CubicSpline CONT_OFFSET = new CubicSpline(
            new double[]{-1.10, -0.55, -0.19, -0.11, 0.03, 0.30, 0.70, 1.00},
            new double[]{-0.18, -0.26, -0.08, -0.005, 0.04, 0.14, 0.25, 0.30},
            new double[]{ 0.00,  0.15,  0.55,  0.35,  0.22, 0.35, 0.20, 0.05}
    );

    private static final CubicSpline EROSION_MULT = new CubicSpline(
            new double[]{-0.85, -0.55, -0.35, -0.15, 0.10, 0.45, 0.85},
            new double[]{ 0.55,  0.40,  0.22,  0.08, 0.02, 0.00,-0.02},
            new double[]{ 0.00, -0.45, -0.70, -0.45,-0.15, 0.00, 0.00}
    );

    public static double offset(double c, double e, double pv, int worldType) {
        double base = CONT_OFFSET.sample(c);
        double inland = smoothstep(-0.14, 0.12, c);
        double hillOrMnt = Math.max(0.0, EROSION_MULT.sample(e)) * inland;
        double ridgeBoost = smoothstep(-0.20, 0.85, pv);
        double o = base + hillOrMnt * (0.28 + 0.92 * ridgeBoost);

        // Smooth winding River channel cut when PV dips into Valleys (PV < -0.72)
        double riverDepth = (1.0 - smoothstep(-0.95, -0.72, pv)) * smoothstep(-0.10, 0.04, c) * smoothstep(-0.28, 0.05, e);
        o = o * (1.0 - riverDepth * 0.94) + (-0.085) * (riverDepth * 0.94);

        if (worldType == 3 && o > 0.0) {
            o *= 1.50;
        }
        return clamp(o, -0.45, 1.15);
    }

    public static double factor(double c, double e, double pv, int worldType) {
        double flatPlains = smoothstep(0.0, 0.65, e);
        double coast = 1.0 - smoothstep(-0.22, 0.05, c);
        double mnt = smoothstep(-0.20, -0.65, e) * smoothstep(0.05, 0.35, c);
        double f = 4.6 + flatPlains * 4.4 + coast * 1.6 - mnt * 2.8 - Math.max(0.0, pv) * mnt * 0.7;
        if (worldType == 3 && c > -0.12) f *= 0.65;
        return clamp(f, 1.25, 10.0);
    }

    public static double jaggedness(double c, double e, double pv, int worldType) {
        double mnt = smoothstep(-0.28, -0.72, e) * smoothstep(0.08, 0.32, c) * smoothstep(0.32, 0.82, pv);
        double j = mnt * (worldType == 3 ? 1.15 : 0.75);
        return clamp(j, 0.0, 1.2);
    }
}
