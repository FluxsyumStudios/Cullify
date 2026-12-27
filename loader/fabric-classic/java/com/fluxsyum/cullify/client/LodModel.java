package com.fluxsyum.cullify.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;

/** A plant model at one level of detail. Everything but the quads comes from the original. */
final class LodModel implements BakedModel {
    private final BakedModel source;
    private final PlantLod lod;
    private final int level;
    private final Map<List<BakedQuad>, List<BakedQuad>[]> cache = PlantLod.newCache();

    LodModel(BakedModel source, PlantLod lod, int level) {
        this.source = source;
        this.lod = lod;
        this.level = level;
    }

    /** Models that draw through Fabric's renderer API do not expose plain quads. */
    static boolean supports(BakedModel model) {
        return model.isVanillaAdapter();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        List<BakedQuad> quads = source.getQuads(state, side, random);
        return side == null ? lod.simplify(quads, random, level, cache) : quads;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return source.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return source.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return source.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return source.isCustomRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return source.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return source.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return source.getOverrides();
    }
}
