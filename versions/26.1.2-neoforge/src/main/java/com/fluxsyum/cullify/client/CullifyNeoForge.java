package com.fluxsyum.cullify.client;

import com.fluxsyum.cullify.Cullify;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Cullify.ID, dist = Dist.CLIENT)
public final class CullifyNeoForge {
    public CullifyNeoForge(IEventBus modBus, ModContainer container) {
        MinecraftHost host = new MinecraftHost();
        Cullify.init(FMLPaths.CONFIGDIR.get(), host);
        KeyMapping key = new KeyMapping("key.cullify.config", InputConstants.KEY_K, KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Cullify.ID, Cullify.ID)));
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(key));
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                Cullify.registerCommands(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (key.consumeClick()) host.openScreen();
        });
        container.registerExtensionPoint(IConfigScreenFactory.class, (IConfigScreenFactory) (mod, parent) -> new CullifyScreen(parent));
    }
}
