package com.fluxsyum.cullify.client;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;

/** Modded plants without a known base class are recognised by the sound they make. */
final class PlantSounds {
    private PlantSounds() {
    }

    static boolean isPlant(BlockState state) {
        ResourceKey<BlockSoundSet> sounds = state.getSounds().orElse(null);
        return sounds == BlockSoundSets.GRASS || sounds == BlockSoundSets.WET_GRASS || sounds == BlockSoundSets.CROP;
    }
}
