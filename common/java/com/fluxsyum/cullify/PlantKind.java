package com.fluxsyum.cullify;

public enum PlantKind {
    GRASS, FLOWER, OTHER;

    public boolean enabled(Config config) {
        return switch (this) {
            case GRASS -> config.grass;
            case FLOWER -> config.flowers;
            case OTHER -> config.otherPlants;
        };
    }
}
