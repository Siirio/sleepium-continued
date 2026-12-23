package dev.lull.nat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

/**
 * One vanilla noise written out for native/src/noise.rs, little-endian. An octave is 288 bytes: present (u64),
 * origin (3 x f64), permutation (256 bytes).
 *
 * <ul>
 * <li>Blended: xz multiplier, y multiplier, xz factor, y factor, smear (f64), then 8 main, 16 lower and 16 upper
 * octaves in the order {@code getOctaveNoise} numbers them.
 * <li>Normal: value factor (f64), then two Perlin noises: lowest input factor, lowest value factor (f64), level count
 * (u64), then per level an octave and its amplitude (f64).
 * </ul>
 */
public final class NoisePrograms {
    private static final int OCTAVE = 8 + 3 * 8 + 256;
    private static final int MAIN = 8;
    private static final int SIDE = 16;

    private NoisePrograms() {}

    /** An {@code ImprovedNoise}: its offset and its 256-entry permutation. */
    public record Octave(double x, double y, double z, byte[] permutation) {
        public Octave {
            Objects.requireNonNull(permutation, "permutation");
            if (permutation.length != 256) {
                throw new IllegalArgumentException("permutation must hold 256 entries, not " + permutation.length);
            }
        }
    }

    /** A {@code PerlinNoise}: {@code levels} may hold nulls; {@code amplitudes} is as long. */
    public record Perlin(Octave[] levels, double[] amplitudes, double inputFactor, double valueFactor) {
        public Perlin {
            Objects.requireNonNull(levels, "levels");
            Objects.requireNonNull(amplitudes, "amplitudes");
            if (levels.length != amplitudes.length) {
                throw new IllegalArgumentException("levels " + levels.length + ", amplitudes " + amplitudes.length);
            }
        }
    }

    /** The factors of {@code BlendedNoise}, in its own names. */
    public record BlendedFactors(double xzMultiplier, double yMultiplier, double xzFactor, double yFactor,
            double smearScaleMultiplier) {}

    public static ByteBuffer blended(BlendedFactors factors, Octave[] main, Octave[] lower, Octave[] upper) {
        Objects.requireNonNull(factors, "factors");
        requireLength(main, MAIN, "main");
        requireLength(lower, SIDE, "lower");
        requireLength(upper, SIDE, "upper");
        ByteBuffer out = buffer(5 * 8 + (MAIN + 2 * SIDE) * OCTAVE);
        out.putDouble(factors.xzMultiplier).putDouble(factors.yMultiplier).putDouble(factors.xzFactor)
                .putDouble(factors.yFactor).putDouble(factors.smearScaleMultiplier);
        for (Octave[] set : new Octave[][] {main, lower, upper}) {
            for (Octave octave : set) put(out, octave);
        }
        return out.flip();
    }

    /** The program of a normal noise (any number of levels). */
    public static ByteBuffer normal(Perlin first, Perlin second, double valueFactor) {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        ByteBuffer out = buffer(8 + 2 * 24 + (first.levels.length + second.levels.length) * (OCTAVE + 8));
        out.putDouble(valueFactor);
        for (Perlin perlin : new Perlin[] {first, second}) {
            out.putDouble(perlin.inputFactor).putDouble(perlin.valueFactor).putLong(perlin.levels.length);
            for (int i = 0; i < perlin.levels.length; i++) {
                put(out, perlin.levels[i]);
                out.putDouble(perlin.amplitudes[i]);
            }
        }
        return out.flip();
    }

    private static void requireLength(Octave[] octaves, int length, String name) {
        Objects.requireNonNull(octaves, name);
        if (octaves.length != length) {
            throw new IllegalArgumentException(name + " must hold " + length + " octaves, not " + octaves.length);
        }
    }

    private static ByteBuffer buffer(int bytes) {
        return ByteBuffer.allocateDirect(bytes).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static void put(ByteBuffer out, Octave octave) {
        if (octave == null) {
            out.put(new byte[OCTAVE]);
            return;
        }
        out.putLong(1).putDouble(octave.x).putDouble(octave.y).putDouble(octave.z).put(octave.permutation);
    }
}
