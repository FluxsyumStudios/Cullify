package com.fluxsyum.cullify.client;

import com.fluxsyum.cullify.Cullify;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(Cullify.ID)
public final class CullifyForge {
    public CullifyForge() {
        if (FMLEnvironment.dist == Dist.CLIENT) Client.init();
    }

    /** Separate class so a dedicated server never loads client code. */
    private static final class Client {
        static void init() {
            MinecraftHost host = new MinecraftHost();
            Cullify.init(FMLPaths.CONFIGDIR.get(), host);
            KeyMapping key = new KeyMapping("key.cullify.config", InputConstants.KEY_K, "key.categories.cullify");
            FMLJavaModLoadingContext.get().getModEventBus()
                    .addListener((RegisterKeyMappingsEvent event) -> event.register(key));
            MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                    Cullify.registerCommands(event.getDispatcher()));
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
                if (event.phase == TickEvent.Phase.END && key.consumeClick()) host.openScreen();
            });
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new CullifyScreen(parent)));
        }
    }
}
