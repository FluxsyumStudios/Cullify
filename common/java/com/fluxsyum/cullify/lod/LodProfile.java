package com.fluxsyum.cullify.lod;

import com.fluxsyum.cullify.Config;

/**
 * What each level of detail looks like and where it starts. Immutable, so mesh threads can read
 * the current profile without locks.
 *
 * <p>Level 0 is the original model and {@link #HIDDEN} is nothing (only with a hide distance).
 * The levels in between are small steps of one gradual change. Each plant has its own moment to
 * lose one of its two planes and, when thinned out, to sink into the ground, and does both over
 * several steps. Neighbouring levels therefore look almost the same and no border is visible.
 */
public final class LodProfile {
    /** Number of steps between the original model and the simplest one. */
    public static final int STEPS = 8;
    public static final int HIDDEN = STEPS + 1;
    /** Sizes a shrinking plant goes through. */
    public static final int HEIGHTS = 4;
    /** Sizes the second plane goes through while it closes; 0 is gone. */
    public static final int SPREADS = 3;

    /** The simplest level starts at this many times the full detail distance. */
    private static final double REACH = 3.5;
    /** Share of the whole change that one plant takes to disappear. */
    private static final float FADE = 0.3f;
    private static final float MAX_WIDTH = 1.8f;
    private static final double MARGIN_SEEN = 16;
    private static final double MARGIN_UNSEEN = 4;
    private static final int UNSEEN_STEP = 2;

    public final boolean enabled;
    private final float[] starts = new float[HIDDEN + 1];
    private final float far;
    private final float farWidth;

    public LodProfile(Config config) {
        enabled = config.enabled;
        for (int level = 1; level <= STEPS; level++) {
            starts[level] = (float) (config.detailDistance * Math.pow(REACH, (level - 1.0) / (STEPS - 1)));
        }
        starts[HIDDEN] = config.hideDistance <= 0 ? Float.MAX_VALUE : config.hideDistance;
        far = config.farDetail / 100f;
        farWidth = Math.min(MAX_WIDTH, 1f / (float) Math.sqrt(far));
    }

    /** Height of a plant that may be thinned out, from {@link #HEIGHTS} (full) to 0 (gone). */
    public int height(long bits, int level) {
        if (level == HIDDEN) return 0;
        float order = (bits >>> 40) / (float) (1 << 24);
        if (level == 0 || order < far) return HEIGHTS;
        float gone = FADE + (1f - order) / (1f - far) * (1f - FADE);
        return size((gone - progress(level)) / FADE, HEIGHTS);
    }

    /** Width of the plane that is closing, from {@link #SPREADS} (full) to 0 (gone). */
    public int spread(long bits, int level) {
        if (level == 0) return SPREADS;
        float gone = FADE * (0.7f + (bits >>> 16 & 0xffff) / 65535f);
        return size((gone - progress(level)) / FADE + 0.2f, SPREADS);
    }

    /** Survivors get wider to keep the ground covered. */
    public float width(int level) {
        return 1f + (farWidth - 1f) * Math.max(0f, (progress(Math.min(level, STEPS)) - FADE) / (1f - FADE));
    }

    public int levelAt(double distance) {
        if (distance >= starts[HIDDEN]) return HIDDEN;
        int level = 0;
        while (level < STEPS && distance >= starts[level + 1]) level++;
        return level;
    }

    /**
     * Level a column should move to, given the one it is drawn with now. It must recede some extra
     * blocks before it loses detail, so walking back and forth is free. Off screen nobody sees the
     * step, so the margin is short and levels are skipped to save rebuilds.
     */
    int next(int current, double distance, boolean seen) {
        int wanted = levelAt(distance);
        if (wanted <= current) return wanted;
        int lower = levelAt(distance - (seen ? MARGIN_SEEN : MARGIN_UNSEEN));
        return lower >= current + (seen ? 1 : UNSEEN_STEP) ? lower : current;
    }

    private static float progress(int level) {
        return (float) level / STEPS;
    }

    private static int size(float share, int sizes) {
        return Math.max(0, Math.min(sizes, (int) Math.ceil(share * sizes)));
    }
}
