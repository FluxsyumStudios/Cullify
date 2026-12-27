package com.fluxsyum.cullify.mixin;

import com.fluxsyum.cullify.lod.MeshContext;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells Sodium's worker thread which section it is building. Only names are referenced, and every
 * hook is optional, so an unexpected Sodium version disables the effect instead of crashing.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class SodiumMeshMixin {
    private static final String SECTION = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSection;";

    @ModifyExpressionValue(method = "execute*", require = 0, remap = false,
            at = @At(value = "INVOKE", target = SECTION + "getOriginX()I", ordinal = 0, remap = false))
    private int cullify$originX(int x) {
        MeshContext.beginX(x);
        return x;
    }

    @ModifyExpressionValue(method = "execute*", require = 0, remap = false,
            at = @At(value = "INVOKE", target = SECTION + "getOriginY()I", ordinal = 0, remap = false))
    private int cullify$originY(int y) {
        MeshContext.beginY(y);
        return y;
    }

    @ModifyExpressionValue(method = "execute*", require = 0, remap = false,
            at = @At(value = "INVOKE", target = SECTION + "getOriginZ()I", ordinal = 0, remap = false))
    private int cullify$originZ(int z) {
        MeshContext.beginZ(z);
        return z;
    }

    @Inject(method = "execute*", require = 0, remap = false, at = @At("RETURN"))
    private void cullify$end(CallbackInfoReturnable<?> info) {
        MeshContext.end();
    }
}
