package com.fluxsyum.cullify.client;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/** Modded plants without a known base class are recognised by the sound they make. */
final class PlantSounds {
    private PlantSounds() {
    }

    static boolean isPlant(BlockState state) {
        SoundType sound = state.getSoundType();
        return sound == SoundType.GRASS || sound == SoundType.WET_GRASS || sound == SoundType.CROP;
    }
}
