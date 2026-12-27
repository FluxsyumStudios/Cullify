package com.fluxsyum.cullify.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;
import java.util.Map;

/** A plant model at one level of detail. Everything but the quads comes from the original. */
final class LodModel extends BakedModelWrapper<BakedModel> {
    private final PlantLod lod;
    private final int level;
    private final Map<List<BakedQuad>, List<BakedQuad>[]> cache = PlantLod.newCache();

    LodModel(BakedModel source, PlantLod lod, int level) {
        super(source);
        this.lod = lod;
        this.level = level;
    }

    static boolean supports(BakedModel model) {
        return true;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        List<BakedQuad> quads = originalModel.getQuads(state, side, random);
        return side == null ? lod.simplify(quads, random, level, cache) : quads;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
        List<BakedQuad> quads = originalModel.getQuads(state, side, random, data, type);
        return side == null ? lod.simplify(quads, random, level, cache) : quads;
    }
}
