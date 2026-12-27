package com.fluxsyum.cullify.client;

import com.fluxsyum.cullify.Cullify;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(Cullify.ID)
public final class CullifyForge {
    public CullifyForge(FMLJavaModLoadingContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) Client.init(context);
    }

    /** Separate class so a dedicated server never loads client code. */
    private static final class Client {
        static void init(FMLJavaModLoadingContext context) {
            MinecraftHost host = new MinecraftHost();
            Cullify.init(FMLPaths.CONFIGDIR.get(), host);
            KeyMapping key = new KeyMapping("key.cullify.config", InputConstants.KEY_K,
                    KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Cullify.ID, Cullify.ID)));
            RegisterKeyMappingsEvent.BUS.addListener((RegisterKeyMappingsEvent event) -> event.register(key));
            RegisterClientCommandsEvent.BUS.addListener((RegisterClientCommandsEvent event) ->
                    Cullify.registerCommands(event.getDispatcher()));
            TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) -> {
                if (key.consumeClick()) host.openScreen();
            });
            ConfigScreenHandler.ConfigScreenFactory.register(context, CullifyScreen::new);
        }
    }
}
