package com.fluxsyum.cullify.mixin;

import com.fluxsyum.cullify.lod.MeshContext;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells Embeddium's worker thread which section it is building. */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class EmbeddiumMeshMixin {
    @Shadow(remap = false)
    @Final
    private RenderSection render;

    @Inject(method = "execute*", require = 0, remap = false, at = @At("HEAD"))
    private void cullify$begin(CallbackInfoReturnable<?> info) {
        MeshContext.begin(render.getOriginX(), render.getOriginY(), render.getOriginZ());
    }

    @Inject(method = "execute*", require = 0, remap = false, at = @At("RETURN"))
    private void cullify$end(CallbackInfoReturnable<?> info) {
        MeshContext.end();
    }
}
