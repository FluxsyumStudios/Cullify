package com.fluxsyum.cullify.lod;

import java.util.Arrays;

/**
 * Decides which columns change level as the camera moves, and spreads the rebuilds over time.
 *
 * <p>Work only happens when the camera has moved a few blocks. Columns that just came into range
 * get their level before their first mesh, so they cost nothing extra. Columns behind the camera
 * lose detail early, so the change is over before the player looks back. Client thread only.
 */
public final class LodScheduler {
    /** Rebuild requests go here. Section Y is absolute. */
    public interface Rebuilder {
        void rebuild(int chunkX, int sectionY, int chunkZ);
    }

    /** Above this many blocks per tick (elytra, boats on ice) only gains in detail are applied. */
    private static final double FAST = 0.9;
    private static final long LOSING_DETAIL = 1L << 20;
    private static final double SCAN_EVERY = 4;
    /** Cosine of the angle from the view direction beyond which a column is off screen. */
    private static final double EDGE_OF_VIEW = 0.2;
    private static final int LOSING_PER_TICK = 3;

    private final LodField field;
    private long[] pending = new long[256];
    private int pendingCount;
    private int pendingNext;

    private boolean started;
    private int centerX;
    private int centerZ;
    private int radius;
    private double lastX;
    private double lastZ;
    private double scanX;
    private double scanZ;
    private double lookX;
    private double lookZ;

    public LodScheduler(LodField field) {
        this.field = field;
    }

    /** Forgets everything. Call when the level changes or all chunks are about to be rebuilt. */
    public void reset() {
        field.clear();
        started = false;
        pendingCount = pendingNext = 0;
    }

    public int pending() {
        return pendingCount - pendingNext;
    }

    public int tick(LodProfile profile, double x, double z, float yaw, int viewDistance, int minSection, int maxSection,
                    int budget, Rebuilder out) {
        int cx = (int) Math.floor(x) >> 4;
        int cz = (int) Math.floor(z) >> 4;
        int r = Math.min(viewDistance + 2, LodField.MAX_RADIUS);
        lookX = -Math.sin(Math.toRadians(yaw));
        lookZ = Math.cos(Math.toRadians(yaw));
        if (!started || cx != centerX || cz != centerZ || r != radius
                || Math.hypot(x - scanX, z - scanZ) >= SCAN_EVERY) {
            scanX = x;
            scanZ = z;
            scan(profile, x, z, cx, cz, r);
        }
        double speed = Math.hypot(x - lastX, z - lastZ);
        lastX = x;
        lastZ = z;
        return drain(profile, x, z, minSection, maxSection, budget, speed > FAST, out);
    }

    private void scan(LodProfile profile, double x, double z, int cx, int cz, int r) {
        boolean first = !started;
        if (!first) {
            for (int ox = centerX - radius; ox <= centerX + radius; ox++) {
                for (int oz = centerZ - radius; oz <= centerZ + radius; oz++) {
                    if (Math.abs(ox - cx) > r || Math.abs(oz - cz) > r) field.forget(LodField.index(ox, oz));
                }
            }
        }

        pendingCount = pendingNext = 0;
        for (int px = cx - r; px <= cx + r; px++) {
            for (int pz = cz - r; pz <= cz + r; pz++) {
                int index = LodField.index(px, pz);
                double distance = distance(px, pz, x, z);
                boolean entering = first || Math.abs(px - centerX) > radius || Math.abs(pz - centerZ) > radius;
                if (entering) {
                    field.setLevel(index, profile.levelAt(distance));
                    continue;
                }
                int current = field.level(index);
                int next = profile.next(current, distance, seen(px, pz, x, z));
                if (next == current) continue;
                if (field.plants(index) == 0L) {
                    field.setLevel(index, next);
                } else {
                    long priority = (long) distance + (next > current ? LOSING_DETAIL : 0L);
                    queue(priority << 32 | (px - cx + 128) << 8 | (pz - cz + 128));
                }
            }
        }
        Arrays.sort(pending, 0, pendingCount);

        centerX = cx;
        centerZ = cz;
        radius = r;
        if (first) {
            lastX = x;
            lastZ = z;
            started = true;
        }
    }

    private int drain(LodProfile profile, double x, double z, int minSection, int maxSection, int budget,
                      boolean fast, Rebuilder out) {
        int rebuilt = 0;
        int lost = 0;
        while (pendingNext < pendingCount && rebuilt < budget) {
            long entry = pending[pendingNext];
            boolean losing = entry >>> 32 >= LOSING_DETAIL;
            // Losing detail is never urgent: a few columns per tick, and not while travelling fast.
            if (losing && (fast || lost++ == LOSING_PER_TICK)) break;
            pendingNext++;

            int px = centerX + (int) (entry >>> 8 & 255) - 128;
            int pz = centerZ + (int) (entry & 255) - 128;
            int index = LodField.index(px, pz);
            int current = field.level(index);
            int next = profile.next(current, distance(px, pz, x, z), seen(px, pz, x, z));
            if (next == current) continue;

            field.setLevel(index, next);
            long plants = field.plants(index);
            for (int section = minSection; section < maxSection; section++) {
                if ((plants >>> (section & 63) & 1L) != 0L) {
                    out.rebuild(px, section, pz);
                    rebuilt++;
                }
            }
        }
        return rebuilt;
    }

    private void queue(long entry) {
        if (pendingCount == pending.length) pending = Arrays.copyOf(pending, pendingCount * 2);
        pending[pendingCount++] = entry;
    }

    private boolean seen(int chunkX, int chunkZ, double x, double z) {
        double dx = (chunkX << 4) + 8 - x;
        double dz = (chunkZ << 4) + 8 - z;
        return dx * lookX + dz * lookZ >= EDGE_OF_VIEW * Math.hypot(dx, dz);
    }

    /** Horizontal distance from the camera to the nearest point of the column. */
    private static double distance(int chunkX, int chunkZ, double x, double z) {
        double minX = chunkX << 4;
        double minZ = chunkZ << 4;
        double dx = Math.max(0, Math.max(minX - x, x - minX - 16));
        double dz = Math.max(0, Math.max(minZ - z, z - minZ - 16));
        return Math.sqrt(dx * dx + dz * dz);
    }
}
