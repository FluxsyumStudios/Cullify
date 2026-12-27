package com.fluxsyum.cullify.mixin;

import com.fluxsyum.cullify.client.PlantLod;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Keeps the simplified models on the state itself: one field read per block, no map lookup. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateMixin implements PlantLod.Holder {
    @Unique
    private volatile PlantLod cullify$lod;

    @Override
    public PlantLod cullify$lod() {
        return cullify$lod;
    }

    @Override
    public void cullify$lod(PlantLod lod) {
        cullify$lod = lod;
    }
}
