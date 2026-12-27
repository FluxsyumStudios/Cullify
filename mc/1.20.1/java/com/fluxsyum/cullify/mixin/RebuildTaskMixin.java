package com.fluxsyum.cullify.mixin;

import com.fluxsyum.cullify.lod.MeshContext;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells the vanilla mesher's thread which section it is building. */
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public abstract class RebuildTaskMixin {
    @ModifyArg(method = "compile", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;"))
    private BlockPos cullify$begin(BlockPos origin) {
        MeshContext.begin(origin.getX(), origin.getY(), origin.getZ());
        return origin;
    }

    @Inject(method = "compile", at = @At("RETURN"))
    private void cullify$end(CallbackInfoReturnable<?> info) {
        MeshContext.end();
    }
}
