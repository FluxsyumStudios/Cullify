package com.fluxsyum.cullify;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** Everything the player can change. Stored as config/cullify.json on every loader. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final int MIN_DETAIL = 16;
    public static final int MAX_DETAIL = 384;
    public static final int MIN_FAR = 10;
    public static final int MAX_HIDE = 512;

    public enum Preset {
        QUALITY(80, 60), BALANCED(48, 30), PERFORMANCE(24, 15);

        public final int detailDistance;
        public final int farDetail;

        Preset(int detailDistance, int farDetail) {
            this.detailDistance = detailDistance;
            this.farDetail = farDetail;
        }
    }

    public boolean enabled = true;
    /** Blocks around the camera where plants keep their original model. */
    public int detailDistance = Preset.BALANCED.detailDistance;
    /** Percentage of plants drawn at the farthest level. */
    public int farDetail = Preset.BALANCED.farDetail;
    /** Blocks after which plants are not drawn at all. 0 never hides them. */
    public int hideDistance = 0;
    public boolean grass = true;
    public boolean flowers = true;
    public boolean otherPlants = true;
    /** Sections rebuilt per tick at most while walking. */
    public int rebuildsPerTick = 5;
    /** Block ids that always keep their original model, e.g. "minecraft:sugar_cane". */
    public List<String> excluded = new ArrayList<>();

    public static Config load(Path file) {
        try {
            if (Files.exists(file)) {
                Config config = GSON.fromJson(Files.readString(file), Config.class);
                if (config != null) return config.clamp();
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[Cullify] Could not read " + file + ", using defaults: " + e);
        }
        return new Config();
    }

    public void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(this));
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[Cullify] Could not save " + file + ": " + e);
        }
    }

    public Config copy() {
        return GSON.fromJson(GSON.toJson(this), Config.class);
    }

    public boolean sameAs(Config other) {
        return GSON.toJson(this).equals(GSON.toJson(other));
    }

    public boolean matches(Preset preset) {
        return detailDistance == preset.detailDistance && farDetail == preset.farDetail && hideDistance == 0;
    }

    public void apply(Preset preset) {
        detailDistance = preset.detailDistance;
        farDetail = preset.farDetail;
        hideDistance = 0;
    }

    private Config clamp() {
        detailDistance = Math.max(MIN_DETAIL, Math.min(MAX_DETAIL, detailDistance));
        farDetail = Math.max(MIN_FAR, Math.min(100, farDetail));
        hideDistance = Math.max(0, Math.min(MAX_HIDE, hideDistance));
        rebuildsPerTick = Math.max(1, Math.min(16, rebuildsPerTick));
        if (excluded == null) excluded = new ArrayList<>();
        return this;
    }
}
