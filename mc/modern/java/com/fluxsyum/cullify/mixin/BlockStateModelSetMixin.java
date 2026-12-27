package com.fluxsyum.cullify.mixin;

import com.fluxsyum.cullify.client.PlantLod;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every renderer (vanilla, Indigo, Sodium) asks for block models here. */
@Mixin(value = BlockStateModelSet.class, priority = 1100)
public abstract class BlockStateModelSetMixin {
    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private void cullify$simplify(BlockState state, CallbackInfoReturnable<BlockStateModel> info) {
        BlockStateModel model = info.getReturnValue();
        BlockStateModel selected = PlantLod.select(state, model);
        if (selected != model) info.setReturnValue(selected);
    }
}
