package com.fluxsyum.cullify.client;

import com.fluxsyum.cullify.Cullify;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class MinecraftHost implements Cullify.Host {
    /** Looked up on use: mods are created before the game finishes starting. */
    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            Cullify.tick(null, 0, 0, 0, 0, 0);
            return;
        }
        Vec3 camera = mc.gameRenderer.mainCamera().isInitialized()
                ? mc.gameRenderer.mainCamera().position() : mc.player.position();
        Cullify.tick(mc.level, camera.x, camera.z, mc.options.getEffectiveRenderDistance(),
                mc.level.getMinSectionY(), mc.level.getMaxSectionY() + 1);
    }

    @Override
    public void rebuild(int chunkX, int sectionY, int chunkZ) {
        mc().levelExtractor.setSectionDirty(chunkX, sectionY, chunkZ);
    }

    @Override
    public void rebuildAll() {
        mc().levelExtractor.allChanged();
    }

    @Override
    public void message(String text) {
        if (mc().player != null) mc().player.sendSystemMessage(Component.literal(text));
    }

    @Override
    public String translate(String key, Object... args) {
        return I18n.get(key, args);
    }

    @Override
    public void openScreen() {
        mc().gui.setScreen(new CullifyScreen(mc().gui.screen()));
    }

    @Override
    public float yaw() {
        return mc().player.getYRot();
    }

    @Override
    public void setYaw(float yaw) {
        if (mc().player == null) return;
        mc().player.setYRot(yaw);
        mc().player.yRotO = yaw;
    }
}
