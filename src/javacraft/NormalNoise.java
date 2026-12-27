package javacraft;

/**
 * Exact 1.18–1.21.1 Double Octave NormalNoise using Improved Perlin Noise (16 vanilla gradients,
 * quintic fade, octave scaling, and dual 1.0181268882175227x sampling).
 */
public final class NormalNoise {
    private static final double SECOND_FACTOR = 1.0181268882175227;

    private static final class ImprovedPerlin {
        final int[] p = new int[512];
        final double xo, yo, zo;

        ImprovedPerlin(XoroshiroRandom rng) {
            this.xo = rng.nextDouble() * 256.0;
            this.yo = rng.nextDouble() * 256.0;
            this.zo = rng.nextDouble() * 256.0;
            int[] perm = new int[256];
            for (int i = 0; i < 256; i++) perm[i] = i;
            for (int i = 0; i < 256; i++) {
                int j = i + rng.nextInt(256 - i);
                int t = perm[i]; perm[i] = perm[j]; perm[j] = t;
            }
            for (int i = 0; i < 512; i++) p[i] = perm[i & 255];
        }

        private static double fade(double t) {
            return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
        }

        private static double lerp(double t, double a, double b) {
            return a + t * (b - a);
        }

        private static double grad(int hash, double x, double y, double z) {
            switch (hash & 15) {
                case 0: return x + y;
                case 1: return -x + y;
                case 2: return x - y;
                case 3: return -x - y;
                case 4: return x + z;
                case 5: return -x + z;
                case 6: return x - z;
                case 7: return -x - z;
                case 8: return y + z;
                case 9: return -y + z;
                case 10: return y - z;
                case 11: return -y - z;
                case 12: return x + y;
                case 13: return -y + z;
                case 14: return -x + y;
                default: return -y - z;
            }
        }

        double sample(double x, double y, double z) {
            double sx = x + xo, sy = y + yo, sz = z + zo;
            double fx = Math.floor(sx), fy = Math.floor(sy), fz = Math.floor(sz);
            int X = (int) fx & 255, Y = (int) fy & 255, Z = (int) fz & 255;
            double dx = sx - fx, dy = sy - fy, dz = sz - fz;
            double u = fade(dx), v = fade(dy), w = fade(dz);

            int a = p[X] + Y, aa = p[a] + Z, ab = p[a + 1] + Z;
            int b = p[X + 1] + Y, ba = p[b] + Z, bb = p[b + 1] + Z;

            double g000 = grad(p[aa], dx, dy, dz);
            double g100 = grad(p[ba], dx - 1.0, dy, dz);
            double g010 = grad(p[ab], dx, dy - 1.0, dz);
            double g110 = grad(p[bb], dx - 1.0, dy - 1.0, dz);
            double g001 = grad(p[aa + 1], dx, dy, dz - 1.0);
            double g101 = grad(p[ba + 1], dx - 1.0, dy, dz - 1.0);
            double g011 = grad(p[ab + 1], dx, dy - 1.0, dz - 1.0);
            double g111 = grad(p[bb + 1], dx - 1.0, dy - 1.0, dz - 1.0);

            return lerp(w,
                    lerp(v, lerp(u, g000, g100), lerp(u, g010, g110)),
                    lerp(v, lerp(u, g001, g101), lerp(u, g011, g111)));
        }
    }

    private static final class OctavePerlin {
        final ImprovedPerlin[] levels;
        final double[] freqs;
        final double[] amps;
        final int activeCount;

        OctavePerlin(XoroshiroRandom rng, int firstOctave, double[] amplitudes) {
            int n = amplitudes.length;
            this.levels = new ImprovedPerlin[n];
            this.freqs = new double[n];
            this.amps = new double[n];
            double inScale = Math.pow(2.0, firstOctave);
            double outScale = Math.pow(2.0, n - 1) / ((double) (1L << n) - 1.0);
            int active = 0;
            for (int i = 0; i < n; i++) {
                double a = amplitudes[i];
                if (a != 0.0) {
                    levels[i] = new ImprovedPerlin(rng.fork("octave_" + (firstOctave + i)));
                    amps[i] = a * outScale;
                    active++;
                }
                freqs[i] = inScale;
                inScale *= 2.0;
                outScale *= 0.5;
            }
            this.activeCount = Math.max(1, active);
        }

        double sample(double x, double y, double z) {
            double sum = 0.0;
            for (int i = 0; i < levels.length; i++) {
                ImprovedPerlin p = levels[i];
                if (p == null) continue;
                double f = freqs[i];
                sum += p.sample(x * f, y * f, z * f) * amps[i];
            }
            return sum;
        }
    }

    private final OctavePerlin noiseA;
    private final OctavePerlin noiseB;
    private final double valueFactor;

    public NormalNoise(XoroshiroRandom rng, int firstOctave, double... amplitudes) {
        this.noiseA = new OctavePerlin(rng.fork("a"), firstOctave, amplitudes);
        this.noiseB = new OctavePerlin(rng.fork("b"), firstOctave, amplitudes);
        int k = noiseA.activeCount;
        this.valueFactor = (1.0 / 6.0) / (0.1 * (1.0 + 1.0 / k));
    }

    public double sample(double x, double y, double z) {
        double vA = noiseA.sample(x, y, z);
        double vB = noiseB.sample(x * SECOND_FACTOR, y * SECOND_FACTOR, z * SECOND_FACTOR);
        return (vA + vB) * valueFactor;
    }

    public double sample2(double x, double z) {
        return sample(x, 0.0, z);
    }
}
