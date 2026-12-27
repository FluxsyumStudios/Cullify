package com.fluxsyum.cullify.client;

import com.fluxsyum.cullify.Config;
import com.fluxsyum.cullify.Cullify;
import com.fluxsyum.cullify.PlantKind;
import com.fluxsyum.cullify.lod.CrossShape;
import com.fluxsyum.cullify.lod.Lod;
import com.fluxsyum.cullify.lod.LodProfile;
import com.fluxsyum.cullify.lod.MeshContext;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.DryVegetationBlock;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.LeafLitterBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Simplified versions of one block state's model. Built once, then shared by all mesh threads. */
public final class PlantLod {
    /** Implemented by every BlockState through a mixin. */
    public interface Holder {
        PlantLod cullify$lod();

        void cullify$lod(PlantLod lod);
    }

    private static final int SHAPES = LodProfile.HEIGHTS * (LodProfile.SPREADS + 1) * 2;

    private final BlockStateModel source;
    private final int generation;
    private final LodProfile profile;
    /** Indexed by level; null when this block is not a plant we simplify. */
    private final BlockStateModel[] levels;
    private final boolean thin;
    private final boolean upperHalf;

    private PlantLod(BlockState state, BlockStateModel source, int generation) {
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
            levels = new BlockStateModel[LodProfile.HIDDEN + 1];
            levels[0] = source;
            for (int level = 1; level < levels.length; level++) levels[level] = new LodModel(source, this, level);
        }
    }

    /** Model to draw for this state in the section being meshed. */
    public static BlockStateModel select(BlockState state, BlockStateModel model) {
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

    /**
     * Replaces the parts from {@code from} on with their simplified versions. {@code random} must
     * be the one the source model just used, seeded from the block position.
     */
    void simplify(List<BlockStateModelPart> parts, int from, RandomSource random, int level,
                  Map<BlockStateModelPart, BlockStateModelPart[]> cache) {
        long bits = Lod.mix(random.nextLong());
        int height = height(bits, level);
        if (height == 0) {
            while (parts.size() > from) parts.remove(parts.size() - 1);
            return;
        }
        int spread = profile.spread(bits, level);
        int shape = shape(bits, height, spread);
        for (int i = from; i < parts.size(); i++) {
            BlockStateModelPart part = parts.get(i);
            BlockStateModelPart[] shapes = cache.computeIfAbsent(part, p -> new BlockStateModelPart[SHAPES]);
            if (shapes[shape] == null) shapes[shape] = reshape(part, Lod.plane(bits), height, spread, level);
            parts.set(i, shapes[shape]);
        }
    }

    /** Only plants that may be thinned out shrink; the others just lose a plane. */
    private int height(long bits, int level) {
        return thin || level == LodProfile.HIDDEN ? profile.height(bits, level) : LodProfile.HEIGHTS;
    }

    private static int shape(long bits, int height, int spread) {
        return ((height - 1) * (LodProfile.SPREADS + 1) + spread) * 2 + Lod.plane(bits);
    }

    static Map<BlockStateModelPart, BlockStateModelPart[]> newCache() {
        return new ConcurrentHashMap<>();
    }

    /** Racing threads may build the same shape twice, which is harmless: parts are immutable. */
    private BlockStateModelPart reshape(BlockStateModelPart part, int plane, int height, int spread, int level) {
        List<BakedQuad> quads = part.getQuads(null);
        int[] planes = CrossShape.planes(corners(quads));
        if (planes == null) return part;
        float width = thin ? profile.width(level) : 1f;
        float tall = (float) height / LodProfile.HEIGHTS;
        List<BakedQuad> result = new ArrayList<>();
        for (int i = 0; i < planes.length; i++) {
            boolean closing = planes[i] == 1 - plane;
            if (closing && spread == 0) continue;
            result.add(resize(quads.get(i), closing ? width * spread / LodProfile.SPREADS : width, tall));
        }
        return new LodModel.Part(part, List.copyOf(result));
    }

    private BakedQuad resize(BakedQuad quad, float width, float height) {
        return new BakedQuad(resize(quad.position0(), width, height), resize(quad.position1(), width, height),
                resize(quad.position2(), width, height), resize(quad.position3(), width, height),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                quad.direction(), quad.materialInfo());
    }

    private Vector3fc resize(Vector3fc corner, float width, float height) {
        return new Vector3f(CrossShape.widen(corner.x(), width), CrossShape.sink(corner.y(), height, upperHalf),
                CrossShape.widen(corner.z(), width));
    }

    private static List<float[]> corners(List<BakedQuad> quads) {
        List<float[]> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            float[] corners = new float[12];
            for (int i = 0; i < 12; i++) corners[i] = quad.position(i / 3).get(i % 3);
            result.add(corners);
        }
        return result;
    }

    private static PlantKind kindOf(BlockState state, BlockStateModel model) {
        Config config = Cullify.config();
        try {
            if (!isPlant(state) || !LodModel.supports(model)
                    || config.excluded.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString())
                    || !isCross(model)) {
                return null;
            }
        } catch (RuntimeException e) {
            return null; // A modded model that cannot be inspected keeps its own look.
        }
        PlantKind kind;
        if (state.getBlock() instanceof FlowerBlock || state.getBlock() instanceof TallFlowerBlock
                || state.is(BlockTags.FLOWERS)) {
            kind = PlantKind.FLOWER;
        } else if (state.canBeReplaced() && state.getFluidState().isEmpty() && !(state.getBlock() instanceof DryVegetationBlock)) {
            kind = PlantKind.GRASS;
        } else {
            kind = PlantKind.OTHER;
        }
        return kind.enabled(config) ? kind : null;
    }

    private static boolean isCross(BlockStateModel model) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(42L), parts);
        return !parts.isEmpty() && CrossShape.planes(corners(parts.get(0).getQuads(null))) != null;
    }

    private static boolean isPlant(BlockState state) {
        if (state.getBlock() instanceof FlowerBedBlock || state.getBlock() instanceof LeafLitterBlock) return false;
        if (state.getBlock() instanceof VegetationBlock || state.getBlock() instanceof GrowingPlantBlock
                || state.getBlock() instanceof SugarCaneBlock || state.is(BlockTags.FLOWERS)) {
            return true;
        }
        return PlantSounds.isPlant(state) && state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }
}
