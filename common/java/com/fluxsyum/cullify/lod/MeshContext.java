package com.fluxsyum.cullify.lod;

/** The section the current thread is meshing. Threads that are not meshing always get level 0. */
public final class MeshContext {
    private static final ThreadLocal<MeshContext> CURRENT = ThreadLocal.withInitial(MeshContext::new);

    private boolean meshing;
    private int blockX;
    private int blockY;
    private int index;
    private int level;
    private long sectionBit;

    private MeshContext() {
    }

    public static void begin(int blockX, int blockY, int blockZ) {
        CURRENT.get().start(blockX, blockY, blockZ);
    }

    /** For renderers that expose the origin one axis at a time; Z must come last. */
    public static void beginX(int blockX) {
        CURRENT.get().blockX = blockX;
    }

    public static void beginY(int blockY) {
        CURRENT.get().blockY = blockY;
    }

    public static void beginZ(int blockZ) {
        MeshContext context = CURRENT.get();
        context.start(context.blockX, context.blockY, blockZ);
    }

    public static void end() {
        CURRENT.get().meshing = false;
    }

    /** Level for the plant about to be drawn. Also records that this section has plants. */
    public static int levelForPlant() {
        MeshContext context = CURRENT.get();
        if (!context.meshing) return 0;
        if (context.sectionBit != 0L) {
            Lod.FIELD.markPlants(context.index, context.sectionBit);
            context.sectionBit = 0L;
        }
        return context.level;
    }

    private void start(int x, int y, int z) {
        index = LodField.index(x >> 4, z >> 4);
        level = Lod.FIELD.level(index);
        sectionBit = 1L << (y >> 4 & 63);
        meshing = true;
    }
}
