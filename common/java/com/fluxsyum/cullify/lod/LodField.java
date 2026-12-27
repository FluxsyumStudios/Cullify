package com.fluxsyum.cullify.lod;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLongArray;

/**
 * Level of detail of every loaded chunk column, plus which of its sections contain plants.
 *
 * <p>Columns wrap around a fixed grid, so nothing is allocated while playing. The client thread
 * is the only writer of levels; mesh threads read levels and set plant bits. A level is always
 * written before the rebuild that uses it is queued.
 */
public final class LodField {
    /** Wider than any window we track, so two tracked columns never share a cell. */
    static final int SIZE = 256;
    static final int MAX_RADIUS = SIZE / 2 - 1;

    private final byte[] levels = new byte[SIZE * SIZE];
    private final AtomicLongArray plants = new AtomicLongArray(SIZE * SIZE);

    static int index(int chunkX, int chunkZ) {
        return (chunkX & SIZE - 1) << 8 | chunkZ & SIZE - 1;
    }

    int level(int index) {
        return levels[index];
    }

    void setLevel(int index, int level) {
        levels[index] = (byte) level;
    }

    /** Bit n is set when section n (mod 64) had a plant the last time it was meshed. */
    long plants(int index) {
        return plants.get(index);
    }

    void markPlants(int index, long bit) {
        long seen = plants.get(index);
        while ((seen & bit) == 0 && !plants.compareAndSet(index, seen, seen | bit)) {
            seen = plants.get(index);
        }
    }

    void forget(int index) {
        plants.set(index, 0L);
    }

    void clear() {
        Arrays.fill(levels, (byte) 0);
        for (int i = 0; i < plants.length(); i++) plants.set(i, 0L);
    }
}
