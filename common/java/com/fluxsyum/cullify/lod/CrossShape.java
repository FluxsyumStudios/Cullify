package com.fluxsyum.cullify.lod;

import java.util.List;

/**
 * Finds the two crossed planes of a plant model, from raw quad corners (12 floats per quad).
 * Working on geometry instead of block names is what makes modded plants work.
 */
public final class CrossShape {
    private static final int MAX_QUADS = 32;

    private CrossShape() {
    }

    /** Plane (0 or 1) of each quad, -1 for quads to always keep, or null if this is not a cross. */
    public static int[] planes(List<float[]> quads) {
        if (quads.size() < 2 || quads.size() > MAX_QUADS) return null;
        int[] planes = new int[quads.size()];
        double[] first = null;
        boolean crossed = false;
        for (int i = 0; i < planes.length; i++) {
            double[] n = normal(quads.get(i));
            if (n == null || Math.abs(n[1]) > 0.2) {
                planes[i] = -1;
                continue;
            }
            if (first == null) first = n;
            boolean parallel = Math.abs(n[0] * first[0] + n[2] * first[2]) > 0.7;
            planes[i] = parallel ? 0 : 1;
            crossed |= !parallel;
        }
        return crossed ? planes : null;
    }

    /** Stretches a corner sideways, away from the middle of the block. */
    public static float widen(float coordinate, float factor) {
        return 0.5f + (coordinate - 0.5f) * factor;
    }

    /**
     * Lowers a corner of a plant that stands on the ground. The upper half of a tall plant comes
     * down with its lower half, so the two never come apart.
     */
    public static float sink(float y, float factor, boolean upperHalf) {
        return upperHalf ? (1f + y) * factor - 1f : y * factor;
    }

    private static double[] normal(float[] p) {
        double ax = p[6] - p[0], ay = p[7] - p[1], az = p[8] - p[2];
        double bx = p[9] - p[3], by = p[10] - p[4], bz = p[11] - p[5];
        double x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx;
        double length = Math.sqrt(x * x + y * y + z * z);
        return length < 1e-6 ? null : new double[] {x / length, y / length, z / length};
    }
}
