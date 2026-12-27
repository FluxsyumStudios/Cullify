package com.fluxsyum.cullify.mixin;

import com.fluxsyum.cullify.client.PlantLod;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every renderer (vanilla, Indigo, Sodium, Embeddium) asks for block models here. */
@Mixin(value = BlockModelShaper.class, priority = 1100)
public abstract class BlockModelShaperMixin {
    @Inject(method = "getBlockModel", at = @At("RETURN"), cancellable = true)
    private void cullify$simplify(BlockState state, CallbackInfoReturnable<BakedModel> info) {
        BakedModel model = info.getReturnValue();
        BakedModel selected = PlantLod.select(state, model);
        if (selected != model) info.setReturnValue(selected);
    }
}
