package com.fluxsyum.cullify.client;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.WeightedVariants;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import java.util.List;
import java.util.Map;

/** A plant model at one level of detail. Everything but the quads comes from the original. */
final class LodModel implements BlockStateModel {
    private final BlockStateModel source;
    private final PlantLod lod;
    private final int level;
    private final Map<BlockStateModelPart, BlockStateModelPart[]> cache = PlantLod.newCache();

    LodModel(BlockStateModel source, PlantLod lod, int level) {
        this.source = source;
        this.lod = lod;
        this.level = level;
    }

    /** Only the game's own model types: custom ones may create new parts on every call. */
    static boolean supports(BlockStateModel model) {
        return model.getClass() == SingleVariant.class || model.getClass() == WeightedVariants.class;
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
        int from = output.size();
        source.collectParts(random, output);
        lod.simplify(output, from, random, level, cache);
    }

    @Override
    public Material.Baked particleMaterial() {
        return source.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return source.materialFlags();
    }

    record Part(BlockStateModelPart source, List<BakedQuad> quads) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(Direction side) {
            return side == null ? quads : source.getQuads(side);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return source.useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return source.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return source.materialFlags();
        }
    }
}
