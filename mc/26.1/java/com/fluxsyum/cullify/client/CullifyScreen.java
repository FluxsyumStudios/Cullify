package com.fluxsyum.cullify.client;

import com.fluxsyum.cullify.Cullify;
import com.fluxsyum.cullify.ui.Canvas;
import com.fluxsyum.cullify.ui.SettingsView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

public final class CullifyScreen extends Screen {
    public static final Identifier LOGO = Identifier.tryParse("cullify:textures/gui/logo.png");

    private final Screen parent;
    private final SettingsView view = new SettingsView(Cullify.config(), Cullify.viewDistance(),
            this::onClose, Cullify::startBenchmark);

    public CullifyScreen(Screen parent) {
        super(Component.literal("Cullify"));
        this.parent = parent;
    }

    /** No blur: the field preview is compared with the world behind it. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    }

    static void open(Screen parent) {
        Minecraft.getInstance().setScreen(new CullifyScreen(parent));
    }

    @Override
    protected void init() {
        view.resize(width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (minecraft.level == null) graphics.fill(0, 0, width, height, 0xFF10130F);
        view.draw(new Canvas() {
            @Override
            public void fill(int x1, int y1, int x2, int y2, int argb) {
                graphics.fill(x1, y1, x2, y2, argb);
            }

            @Override
            public void text(String text, int x, int y, int argb) {
                graphics.text(font, text, x, y, argb, false);
            }

            @Override
            public int textWidth(String text) {
                return font.width(text);
            }

            @Override
            public String translate(String key, Object... args) {
                return I18n.get(key, args);
            }
        }, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean hit = event.button() == 0 ? view.press(event.x(), event.y())
                : event.button() == 1 && view.restore(event.x(), event.y());
        if (!hit) return false;
        if (!view.dragging()) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return view.scroll(mouseX, mouseY, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return view.key(event.key()) || super.keyPressed(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return view.drag(event.x());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        view.release();
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        Cullify.apply(view.config());
    }
}
