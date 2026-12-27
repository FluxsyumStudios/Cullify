package com.fluxsyum.cullify.client;

import com.fluxsyum.cullify.Config;
import com.fluxsyum.cullify.Cullify;
import com.fluxsyum.cullify.PlantKind;
import com.fluxsyum.cullify.lod.CrossShape;
import com.fluxsyum.cullify.lod.Lod;
import com.fluxsyum.cullify.lod.LodProfile;
import com.fluxsyum.cullify.lod.MeshContext;
import com.google.common.collect.MapMaker;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DeadBushBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Simplified versions of one block state's model. Built once, then shared by all mesh threads. */
public final class PlantLod {
    /** Implemented by every BlockState through a mixin. */
    public interface Holder {
        PlantLod cullify$lod();

        void cullify$lod(PlantLod lod);
    }

    private static final int SHAPES = LodProfile.HEIGHTS * (LodProfile.SPREADS + 1) * 2;

    private final BakedModel source;
    private final int generation;
    private final LodProfile profile;
    /** Indexed by level; null when this block is not a plant we simplify. */
    private final BakedModel[] levels;
    private final boolean thin;
    private final boolean upperHalf;

    private PlantLod(BlockState state, BakedModel source, int generation) {
        this.source = source;
        this.generation = generation;
        this.profile = Lod.profile;
        PlantKind kind = kindOf(state, source);
        this.thin = kind == PlantKind.FLOWER || state.canBeReplaced();
        this.upperHalf = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
        if (kind == null) {
            levels = null;
        } else {
            levels = new BakedModel[LodProfile.HIDDEN + 1];
            levels[0] = source;
            for (int level = 1; level < levels.length; level++) levels[level] = new LodModel(source, this, level);
        }
    }

    /** Model to draw for this state in the section being meshed. */
    public static BakedModel select(BlockState state, BakedModel model) {
        Holder holder = (Holder) state;
        PlantLod lod = holder.cullify$lod();
        if (lod == null || lod.source != model || lod.generation != Cullify.generation) {
            lod = new PlantLod(state, model, Cullify.generation);
            holder.cullify$lod(lod);
        }
        if (lod.levels == null) return model;
        int level = MeshContext.levelForPlant();
        return level == 0 || !Lod.profile.enabled ? model : lod.levels[level];
    }

    /** Cache of simplified quads, one per level model. Keys are the lists owned by the source model. */
    static Map<List<BakedQuad>, List<BakedQuad>[]> newCache() {
        return new MapMaker().weakKeys().makeMap();
    }

    /** {@code random} must be the one the source model just used, seeded from the block position. */
    List<BakedQuad> simplify(List<BakedQuad> quads, RandomSource random, int level,
                             Map<List<BakedQuad>, List<BakedQuad>[]> cache) {
        if (quads.isEmpty()) return quads;
        long bits = Lod.mix(random.nextLong());
        int height = height(bits, level);
        if (height == 0) return List.of();
        int spread = profile.spread(bits, level);
        int shape = shape(bits, height, spread);
        List<BakedQuad>[] shapes = cache.computeIfAbsent(quads, q -> newShapes());
        if (shapes[shape] == null) shapes[shape] = reshape(quads, Lod.plane(bits), height, spread, level);
        return shapes[shape];
    }

    /** Only plants that may be thinned out shrink; the others just lose a plane. */
    private int height(long bits, int level) {
        return thin || level == LodProfile.HIDDEN ? profile.height(bits, level) : LodProfile.HEIGHTS;
    }

    private static int shape(long bits, int height, int spread) {
        return ((height - 1) * (LodProfile.SPREADS + 1) + spread) * 2 + Lod.plane(bits);
    }

    @SuppressWarnings("unchecked")
    private static List<BakedQuad>[] newShapes() {
        return new List[SHAPES];
    }

    /** Racing threads may build the same shape twice, which is harmless: the lists are immutable. */
    private List<BakedQuad> reshape(List<BakedQuad> quads, int plane, int height, int spread, int level) {
        int[] planes = CrossShape.planes(corners(quads));
        // Never the key itself: it would keep its own weak cache entry alive.
        if (planes == null) return List.copyOf(quads);
        float width = thin ? profile.width(level) : 1f;
        float tall = (float) height / LodProfile.HEIGHTS;
        List<BakedQuad> result = new ArrayList<>();
        for (int i = 0; i < planes.length; i++) {
            boolean closing = planes[i] == 1 - plane;
            if (closing && spread == 0) continue;
            result.add(resize(quads.get(i), closing ? width * spread / LodProfile.SPREADS : width, tall));
        }
        return List.copyOf(result);
    }

    private BakedQuad resize(BakedQuad quad, float width, float height) {
        int[] data = quad.getVertices().clone();
        int stride = data.length / 4;
        for (int v = 0; v < 4; v++) {
            int at = v * stride;
            data[at] = Float.floatToRawIntBits(CrossShape.widen(Float.intBitsToFloat(data[at]), width));
            data[at + 1] = Float.floatToRawIntBits(CrossShape.sink(Float.intBitsToFloat(data[at + 1]), height, upperHalf));
            data[at + 2] = Float.floatToRawIntBits(CrossShape.widen(Float.intBitsToFloat(data[at + 2]), width));
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    private static List<float[]> corners(List<BakedQuad> quads) {
        List<float[]> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            int[] data = quad.getVertices();
            int stride = data.length / 4;
            float[] corners = new float[12];
            for (int i = 0; i < 12; i++) corners[i] = Float.intBitsToFloat(data[i / 3 * stride + i % 3]);
            result.add(corners);
        }
        return result;
    }

    private static PlantKind kindOf(BlockState state, BakedModel model) {
        Config config = Cullify.config();
        try {
            if (!isPlant(state) || model.isCustomRenderer() || !LodModel.supports(model)
                    || config.excluded.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString())
                    || CrossShape.planes(corners(model.getQuads(state, null, RandomSource.create(42L)))) == null) {
                return null;
            }
        } catch (RuntimeException e) {
            return null; // A modded model that cannot be inspected keeps its own look.
        }
        PlantKind kind;
        if (state.getBlock() instanceof FlowerBlock || state.getBlock() instanceof TallFlowerBlock
                || state.is(BlockTags.FLOWERS)) {
            kind = PlantKind.FLOWER;
        } else if (state.canBeReplaced() && state.getFluidState().isEmpty() && !(state.getBlock() instanceof DeadBushBlock)) {
            kind = PlantKind.GRASS;
        } else {
            kind = PlantKind.OTHER;
        }
        return kind.enabled(config) ? kind : null;
    }

    private static boolean isPlant(BlockState state) {
        if (state.getBlock() instanceof PinkPetalsBlock) return false;
        if (state.getBlock() instanceof BushBlock || state.getBlock() instanceof GrowingPlantBlock
                || state.getBlock() instanceof SugarCaneBlock || state.is(BlockTags.FLOWERS)) {
            return true;
        }
        SoundType sound = state.getSoundType();
        return (sound == SoundType.GRASS || sound == SoundType.WET_GRASS || sound == SoundType.CROP)
                && state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }
}
