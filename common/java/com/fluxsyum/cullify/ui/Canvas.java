package com.fluxsyum.cullify.ui;

/** Drawing calls the settings view needs. Each Minecraft version provides a tiny adapter. */
public interface Canvas {
    void fill(int x1, int y1, int x2, int y2, int argb);

    void text(String text, int x, int y, int argb);

    int textWidth(String text);

    String translate(String key, Object... args);
}
