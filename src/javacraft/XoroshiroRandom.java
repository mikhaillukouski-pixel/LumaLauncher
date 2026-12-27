package javacraft;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Exact Minecraft Java 1.18–1.21.1 Xoroshiro128++ PRNG with SplitMix64 (Stafford Mix 13)
 * and named MD5 fork support for deterministic noise & feature streams.
 */
public final class XoroshiroRandom {
    private long lo, hi;

    public XoroshiroRandom(long worldSeed) {
        long z0 = worldSeed ^ 0x6A09E667F3BCC909L;
        long z1 = z0 + 0x9E3779B97F4A7C15L;
        this.lo = mixStafford13(z0);
        this.hi = mixStafford13(z1);
        if ((this.lo | this.hi) == 0L) {
            this.lo = -7046029254386353131L;
            this.hi = 7640891576956012809L;
        }
    }

    public XoroshiroRandom(long lo, long hi) {
        if ((lo | hi) == 0L) {
            this.lo = -7046029254386353131L;
            this.hi = 7640891576956012809L;
        } else {
            this.lo = lo;
            this.hi = hi;
        }
    }

    public static long mixStafford13(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public XoroshiroRandom fork(String name) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] d = md.digest(name.getBytes(StandardCharsets.UTF_8));
            long hLo = 0L, hHi = 0L;
            for (int i = 0; i < 8; i++) hLo = (hLo << 8) | (d[i] & 0xFFL);
            for (int i = 8; i < 16; i++) hHi = (hHi << 8) | (d[i] & 0xFFL);
            return new XoroshiroRandom(this.lo ^ hLo, this.hi ^ hHi);
        } catch (NoSuchAlgorithmException e) {
            long h1 = mixStafford13(this.lo ^ name.hashCode());
            long h2 = mixStafford13(this.hi ^ ((long) name.length() * 0x9E3779B97F4A7C15L));
            return new XoroshiroRandom(h1, h2);
        }
    }

    public XoroshiroRandom forkPos(int x, int y, int z) {
        long p = positionalHash(this.lo, x, y, z);
        return new XoroshiroRandom(mixStafford13(p ^ this.lo), mixStafford13((p + 0x9E3779B97F4A7C15L) ^ this.hi));
    }

    public long nextLong() {
        long s0 = this.lo, s1 = this.hi;
        long res = Long.rotateLeft(s0 + s1, 17) + s0;
        s1 ^= s0;
        this.lo = Long.rotateLeft(s0, 49) ^ s1 ^ (s1 << 21);
        this.hi = Long.rotateLeft(s1, 28);
        return res;
    }

    public int nextInt() {
        return (int) nextLong();
    }

    public int nextInt(int bound) {
        long r = Integer.toUnsignedLong(nextInt()) * (long) bound;
        long lo32 = r & 0xFFFFFFFFL;
        if (lo32 < bound) {
            int rem = Integer.remainderUnsigned(~bound + 1, bound);
            while (lo32 < rem) {
                r = Integer.toUnsignedLong(nextInt()) * (long) bound;
                lo32 = r & 0xFFFFFFFFL;
            }
        }
        return (int) (r >>> 32);
    }

    public boolean nextBoolean() {
        return (nextLong() & 1L) != 0L;
    }

    public float nextFloat() {
        return (float) ((nextLong() >>> 40) * 5.960464477539063E-8);
    }

    public double nextDouble() {
        return (nextLong() >>> 11) * 1.1102230246251565E-16;
    }

    public static long positionalHash(long seed, int x, int y, int z) {
        long h = seed ^ (x * 3129871L) ^ ((long) z * 116129781L) ^ (long) y;
        h = h * h * 42317861L + h * 11L;
        return mixStafford13(h);
    }

    public static double positionalUnit(long seed, int x, int y, int z) {
        return (positionalHash(seed, x, y, z) >>> 11) * 1.1102230246251565E-16;
    }
}
