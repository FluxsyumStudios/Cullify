package com.fluxsyum.cullify;

import com.fluxsyum.cullify.lod.Lod;
import com.fluxsyum.cullify.lod.LodProfile;
import com.fluxsyum.cullify.lod.LodScheduler;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import java.nio.file.Path;

/** Client-side entry point shared by every Minecraft version and loader. Client thread only. */
public final class Cullify {
    public static final String ID = "cullify";

    /** The few things that need Minecraft classes. */
    public interface Host extends LodScheduler.Rebuilder {
        void rebuildAll();

        void message(String text);

        String translate(String key, Object... args);

        void openScreen();

        float yaw();

        void setYaw(float yaw);
    }

    private static Host host;
    private static Path file;
    private static Config config = new Config();
    private static Object level;
    private static int viewDistance = 12;
    private static boolean rebuildAll;
    private static boolean openScreen;
    private static Benchmark benchmark;
    /** Grows whenever plant classification may have changed (settings, tags of another server). */
    public static volatile int generation;

    private Cullify() {
    }

    public static void init(Path configDir, Host minecraft) {
        host = minecraft;
        file = configDir.resolve("cullify.json");
        config = Config.load(file);
        Lod.profile = new LodProfile(config);
    }

    public static Config config() {
        return config;
    }

    /** Render distance in chunks, as of the last world. */
    public static int viewDistance() {
        return viewDistance;
    }

    /** Applies and saves new settings. Chunks are rebuilt once, only if something changed. */
    public static void apply(Config changed) {
        if (changed.sameAs(config)) return;
        config = changed;
        config.save(file);
        refresh();
    }

    /** Called every client tick; {@code currentLevel} is null outside a world. */
    public static void tick(Object currentLevel, double x, double z, int chunks, int minSection, int maxSection) {
        viewDistance = chunks > 0 ? chunks : viewDistance;
        if (currentLevel != level) {
            level = currentLevel;
            benchmark = null;
            generation++;
            Lod.SCHEDULER.reset();
            Lod.profile = new LodProfile(config);
        }
        if (level == null) return;
        if (openScreen) {
            openScreen = false;
            host.openScreen();
        }
        LodProfile profile = Lod.profile;
        if (rebuildAll) Lod.SCHEDULER.reset();
        if (profile.enabled) {
            Lod.SCHEDULER.tick(profile, x, z, host.yaw(), viewDistance, minSection, maxSection, config.rebuildsPerTick, host);
        }
        if (rebuildAll) {
            rebuildAll = false;
            host.rebuildAll();
        }
    }

    public static void frame() {
        if (benchmark != null && benchmark.frame(System.nanoTime(), host)) {
            benchmark = null;
            if (!config.enabled) refresh();
        }
    }

    public static void startBenchmark() {
        if (benchmark == null && level != null) benchmark = new Benchmark(host.yaw());
    }

    static void setBenchmarkOff(boolean off) {
        Config used = config.copy();
        used.enabled = !off;
        Lod.profile = new LodProfile(used);
        rebuildAll = true;
    }

    public static <S> void registerCommands(CommandDispatcher<S> dispatcher) {
        dispatcher.register(LiteralArgumentBuilder.<S>literal(ID)
                .executes(c -> run(Cullify::requestScreen))
                .then(LiteralArgumentBuilder.<S>literal("menu").executes(c -> run(Cullify::requestScreen)))
                .then(LiteralArgumentBuilder.<S>literal("benchmark").executes(c -> run(Cullify::startBenchmark))));
    }

    /** Opens the settings on the next tick, after the chat that ran the command has closed. */
    private static void requestScreen() {
        openScreen = true;
    }

    private static int run(Runnable action) {
        action.run();
        return 1;
    }

    private static void refresh() {
        Lod.profile = new LodProfile(config);
        generation++;
        rebuildAll = true;
    }
}
