package com.fluxsyum.cullify.client;

import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.minecraft.network.chat.Component;

/** Adds Cullify to Sodium's video settings. Loaded by Sodium 0.8 and newer only. */
public final class SodiumPage implements ConfigEntryPoint {
    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        builder.registerOwnModOptions()
                .setNonTintedIcon(CullifyScreen.LOGO)
                .addPage(builder.createExternalPage()
                        .setName(Component.literal("Cullify"))
                        .setScreenConsumer(CullifyScreen::open));
    }
}
