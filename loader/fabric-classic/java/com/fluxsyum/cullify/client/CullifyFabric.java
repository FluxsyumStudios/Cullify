package com.fluxsyum.cullify.client;

import com.fluxsyum.cullify.Cullify;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;

public final class CullifyFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MinecraftHost host = new MinecraftHost();
        Cullify.init(FabricLoader.getInstance().getConfigDir(), host);
        KeyMapping key = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.cullify.config", InputConstants.KEY_K, "key.categories.cullify"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (key.consumeClick()) host.openScreen();
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) -> Cullify.registerCommands(dispatcher));
    }
}
