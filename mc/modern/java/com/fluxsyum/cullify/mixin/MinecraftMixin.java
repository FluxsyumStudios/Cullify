package com.fluxsyum.cullify.mixin;

import com.fluxsyum.cullify.Cullify;
import com.fluxsyum.cullify.client.MinecraftHost;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void cullify$tick(CallbackInfo info) {
        MinecraftHost.tick((Minecraft) (Object) this);
    }

    @Inject(method = "runTick", at = @At("HEAD"))
    private void cullify$frame(CallbackInfo info) {
        Cullify.frame();
    }
}
