package com.fluxsyum.cullify.lod;

import com.fluxsyum.cullify.Config;

/** Shared level-of-detail state. */
public final class Lod {
    public static final LodField FIELD = new LodField();
    public static final LodScheduler SCHEDULER = new LodScheduler(FIELD);
    public static volatile LodProfile profile = new LodProfile(new Config());

    private Lod() {
    }

    /**
     * Per-plant random bits. {@code seed} must come from the block's own position seed, which
     * both halves of a tall plant share.
     */
    public static long mix(long seed) {
        seed = (seed ^ seed >>> 33) * 0xff51afd7ed558ccdL;
        seed = (seed ^ seed >>> 33) * 0xc4ceb9fe1a85ec53L;
        return seed ^ seed >>> 33;
    }

    /** Which of the two crossed planes a simplified plant keeps. */
    public static int plane(long bits) {
        return (int) (bits & 1L);
    }
}
