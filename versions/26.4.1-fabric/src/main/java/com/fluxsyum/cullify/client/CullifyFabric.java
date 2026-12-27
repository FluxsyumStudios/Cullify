package com.fluxsyum.cullify.client;

import com.fluxsyum.cullify.Cullify;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class CullifyFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MinecraftHost host = new MinecraftHost();
        Cullify.init(FabricLoader.getInstance().getConfigDir(), host);
        KeyMapping key = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.cullify.config", InputConstants.KEY_K,
                        KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Cullify.ID, Cullify.ID))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (key.consumeClick()) host.openScreen();
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) -> Cullify.registerCommands(dispatcher));
    }
}
