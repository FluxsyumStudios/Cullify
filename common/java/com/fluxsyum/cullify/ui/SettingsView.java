package com.fluxsyum.cullify.ui;

import com.fluxsyum.cullify.Config;
import com.fluxsyum.cullify.lod.Lod;
import com.fluxsyum.cullify.lod.LodProfile;

import java.util.Locale;

/**
 * The settings screen. The character from the logo looks over a field, and its light reaches as
 * far as plants keep full detail: dragging the end of the light sets the distance. The plants are
 * shaped by the same {@link LodProfile} the world uses.
 *
 * <p>Texts, the profile and the plant shapes are worked out only when a setting changes. A frame
 * just eases numbers towards their targets and fills rectangles.
 */
public final class SettingsView {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 230;
    private static final int FIELD_HEIGHT = 88;
    private static final int ROW = 18;
    private static final int SLIDER = 130;
    /** The face stands left of the field, which starts here. */
    private static final int FACE = 36;
    private static final int FIELD_WIDTH = WIDTH - FACE - 6;
    private static final float FIELD_BLOCKS = 384f;
    private static final int[] MARKS = {32, 96, 192, 320};

    private static final int PANEL = 0xF2121512;
    private static final int INSET = 0xFF1E231E;
    private static final int LINE = 0xFF3A443A;
    private static final int TEXT = 0xFFF1F6EC;
    private static final int MUTED = 0xFFA6B3A2;
    private static final int ACCENT = 0xFF7DEB7C;
    private static final int ON_ACCENT = 0xFF0E2410;
    private static final int LIGHT = 0xFFFBB0;
    private static final int FIELD_TOP = 0xFF7DF584;
    private static final int FIELD_LOW = 0xFF14AC30;
    private static final int TURF = 0xFFB4F78F;
    private static final int LIT = 0xFFE3FFC4;
    private static final int[] PETALS = {0xFFFF5A4F, 0xFFFFE45C, 0xFF6FD6FF, 0xFFFF9BE0};

    private static final int NONE = -1;
    private static final int DETAIL = 0;
    private static final int FAR = 1;
    private static final int HIDE = 2;
    private static final int PRESETS = 3;
    private static final int KINDS = 6;
    private static final int BENCHMARK = 9;
    private static final int DONE = 10;
    private static final int ENABLED = 11;
    private static final int CONTROLS = 12;

    private static final int PLANTS = (FIELD_WIDTH - 6) / 5;

    private final Runnable close;
    private final Runnable benchmark;
    private final Config config;
    private final int viewBlocks;
    private int left;
    private int top;
    private int dragging = NONE;
    /** Control the arrow keys act on. */
    private int focus = DETAIL;

    // Worked out by refresh()
    private boolean stale = true;
    private final String[] labels = new String[CONTROLS];
    private final String[] hints = new String[CONTROLS];
    private String controlsHint;
    private String detailLabel;
    private String farLabel;
    private String hideLabel;
    private String facesText;
    private int faces;
    private final byte[] height = new byte[PLANTS];
    private final byte[] spread = new byte[PLANTS];
    private final boolean[] lit = new boolean[PLANTS];

    // Animation
    private long lastFrame;
    private float time;
    private final float[] glow = new float[CONTROLS];
    private final float[] on = new float[CONTROLS];
    private final float[] shownHeight = new float[PLANTS];
    private final float[] shownSpread = new float[PLANTS];
    private final float[] shownLight = new float[PLANTS];
    private float beam;
    private float far;
    private float hide;
    private float shownFaces = 100f;
    private int facesDrawn = -1;
    private float lids;
    private float lookX;
    private float lookY;
    private float presetAt;
    private float presetShown;

    public SettingsView(Config current, int viewDistance, Runnable close, Runnable benchmark) {
        this.config = current.copy();
        this.viewBlocks = Math.max(4, viewDistance) * 16;
        this.close = close;
        this.benchmark = benchmark;
        far = fraction(FAR);
        hide = fraction(HIDE);
    }

    /** The edited copy; apply it when the screen closes. */
    public Config config() {
        return config;
    }

    public void resize(int screenWidth, int screenHeight) {
        left = (screenWidth - WIDTH) / 2;
        top = Math.max(2, (screenHeight - HEIGHT) / 2);
    }

    // ---- state ----

    private void refresh(Canvas c) {
        stale = false;
        if (controlsHint == null) {
            controlsHint = c.translate("cullify.hint.controls");
            for (Config.Preset preset : Config.Preset.values()) {
                labels[PRESETS + preset.ordinal()] = c.translate("cullify.preset." + preset.name().toLowerCase(Locale.ROOT));
            }
            labels[FAR] = c.translate("cullify.far_detail");
            labels[HIDE] = c.translate("cullify.hide");
            labels[KINDS] = c.translate("cullify.grass");
            labels[KINDS + 1] = c.translate("cullify.flowers");
            labels[KINDS + 2] = c.translate("cullify.other");
            labels[BENCHMARK] = c.translate("cullify.benchmark");
            labels[DONE] = c.translate("cullify.done");
            labels[ENABLED] = c.translate("cullify.enabled");
            hints[DETAIL] = c.translate("cullify.hint.detail");
            hints[FAR] = c.translate("cullify.hint.far");
            hints[HIDE] = c.translate("cullify.hint.hide");
        }
        detailLabel = c.translate("cullify.full_detail", config.detailDistance);
        farLabel = config.farDetail + "%";
        hideLabel = config.hideDistance == 0 ? c.translate("cullify.hide.never") : c.translate("cullify.blocks", config.hideDistance);

        LodProfile profile = new LodProfile(config);
        for (int i = 0; i < PLANTS; i++) {
            int level = level(profile, blocksAt((plantX(i) - FACE) / (float) FIELD_WIDTH), flower(i));
            height[i] = (byte) profile.height(bits(i), level);
            spread[i] = (byte) profile.spread(bits(i), level);
            lit[i] = level == 0;
        }
        faces = facesDrawn(profile);
    }

    /** Percentage of plant faces left in an open field, out to the current render distance. */
    private int facesDrawn(LodProfile profile) {
        double all = 0, drawn = 0;
        for (int blocks = 4; blocks < viewBlocks; blocks += 8) {
            for (int i = 0; i < 64; i++) {
                long bits = Lod.mix(blocks * 64L + i);
                int level = level(profile, blocks, i % 8 == 0);
                all += 2 * blocks;
                if (profile.height(bits, level) > 0) drawn += (profile.spread(bits, level) > 0 ? 2 : 1) * blocks;
            }
        }
        return (int) Math.round(100 * drawn / all);
    }

    private int level(LodProfile profile, float blocks, boolean flower) {
        return config.enabled && (flower ? config.flowers : config.grass) ? profile.levelAt(blocks) : 0;
    }

    private void animate(int mouseX, int mouseY) {
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        time += dt;
        float fast = 1f - (float) Math.exp(-dt * 18f), slow = 1f - (float) Math.exp(-dt * 9f);

        int hovered = dragging != NONE ? dragging : controlAt(mouseX, mouseY);
        for (int i = 0; i < CONTROLS; i++) {
            glow[i] += ((i == hovered ? 1f : 0f) - glow[i]) * fast;
            on[i] += ((isOn(i) ? 1f : 0f) - on[i]) * fast;
        }
        for (int i = 0; i < PLANTS; i++) {
            shownHeight[i] += (height[i] - shownHeight[i]) * slow;
            shownSpread[i] += (spread[i] - shownSpread[i]) * slow;
            shownLight[i] += ((lit[i] ? 1f : 0f) - shownLight[i]) * slow;
        }
        beam += (fraction(DETAIL) - beam) * (dragging == DETAIL ? fast : slow);
        far += (fraction(FAR) - far) * fast;
        hide += (fraction(HIDE) - hide) * fast;
        shownFaces += (faces - shownFaces) * slow;

        int preset = preset();
        if (preset != NONE) {
            // Appears in place; slides only between two presets.
            presetAt = presetShown < 0.05f ? preset : presetAt + (preset - presetAt) * fast;
        }
        presetShown += ((preset != NONE ? 1f : 0f) - presetShown) * fast;

        boolean blink = time % 4.5f > 4.36f;
        lids += ((!config.enabled ? 0.25f : blink ? 0.1f : 1f) - lids) * (1f - (float) Math.exp(-dt * 30f));
        float dx = mouseX - (left + 18), dy = mouseY - (top + 50);
        float length = Math.max(24f, (float) Math.sqrt(dx * dx + dy * dy));
        lookX += (dx / length - lookX) * slow;
        lookY += (dy / length - lookY) * slow;
    }

    // ---- drawing ----

    public void draw(Canvas c, int mouseX, int mouseY) {
        if (stale || controlsHint == null) refresh(c);
        animate(mouseX, mouseY);

        c.fill(left, top, left + WIDTH, top + HEIGHT, PANEL);
        c.text("Cullify", left + 10, top + 6, TEXT);
        toggle(c);
        drawField(c);

        int y = presetsY(), w = columnWidth();
        for (int i = 0; i < 3; i++) box(c, columnX(i), y, w, mix(INSET, LINE, glow[PRESETS + i]));
        if (presetShown > 0.02f) {
            int x = columnX(0) + Math.round(presetAt * (w + 4)), half = Math.round(w / 2f * presetShown);
            c.fill(x + w / 2 - half, y, x + w / 2 + half, y + 16, ACCENT);
        }
        for (int i = 0; i < 3; i++) centered(c, labels[PRESETS + i], columnX(i), y, on[PRESETS + i] > 0.5f ? ON_ACCENT : TEXT);

        slider(c, FAR, farLabel, far);
        slider(c, HIDE, hideLabel, hide);
        for (int i = 0; i < 3; i++) chip(c, i);

        int hovered = dragging != NONE ? dragging : controlAt(mouseX, mouseY);
        String hint = hovered != NONE && hints[hovered] != null ? hints[hovered] : controlsHint;
        c.text(hint, left + 10, hintY(), MUTED);

        y = footerY();
        box(c, columnX(0), y, w, mix(INSET, LINE, glow[BENCHMARK]));
        centered(c, labels[BENCHMARK], columnX(0), y, TEXT);
        box(c, columnX(2), y, w, mix(LINE, ACCENT, glow[DONE]));
        centered(c, labels[DONE], columnX(2), y, glow[DONE] > 0.5f ? ON_ACCENT : TEXT);
    }

    private void drawField(Canvas c) {
        int x1 = left, x2 = left + WIDTH, y1 = fieldY(), ground = groundY(), end = y1 + FIELD_HEIGHT;
        for (int y = y1; y < ground; y += 8) {
            c.fill(x1, y, x2, Math.min(ground, y + 8), mix(FIELD_TOP, FIELD_LOW, (y - y1) / (float) (ground - y1)));
        }
        c.fill(x1, ground, x2, ground + 1, LIT);
        c.fill(x1, ground + 1, x2, end, TURF);
        for (int blocks : MARKS) {
            int x = x1 + FACE + Math.round(positionOf(blocks) * FIELD_WIDTH);
            c.fill(x, ground + 1, x + 1, ground + 4, 0xFF2E7A2C);
            c.text(Integer.toString(blocks), x + 3, ground + 3, 0xFF2E7A2C);
        }

        int handle = x1 + FACE + Math.round(beam * FIELD_WIDTH);
        drawLight(c, handle, ground);
        for (int i = 0; i < PLANTS; i++) plant(c, i, ground);
        drawFace(c);

        int grip = mix(ACCENT, TEXT, glow[DETAIL]);
        c.fill(handle, y1 + 18, handle + 1, end, grip);
        int size = 2 + Math.round(glow[DETAIL]);
        c.fill(handle - size, ground - 5, handle + size + 1, ground + 6, grip);

        int width = c.textWidth(detailLabel) + 8;
        int x = Math.max(x1 + 4, Math.min(x2 - 4 - width, handle - width / 2));
        c.fill(x, y1 + 18, x + width, y1 + 31, PANEL);
        c.text(detailLabel, x + 4, y1 + 21, TEXT);

        int shown = Math.round(shownFaces);
        if (shown != facesDrawn) {
            facesDrawn = shown;
            facesText = c.translate("cullify.faces", shown + "%");
        }
        c.text(facesText, x2 - 6 - c.textWidth(facesText), y1 + 5, ON_ACCENT);
    }

    /** A stepped cone from the eyes to the handle, fading with distance and with the closed lids. */
    private void drawLight(Canvas c, int handle, int ground) {
        int from = left + 30, eye = fieldY() + 38, length = handle - from;
        if (length <= 0) return;
        for (int x = from; x < handle; x += 4) {
            float t = (x - from) / (float) length;
            int upper = Math.round(eye + (ground - 26 - eye) * t);
            int lower = Math.min(ground, Math.round(eye + 9 + (ground - eye - 9) * Math.min(1f, t * 3f)));
            int alpha = Math.round((150 - 90 * t) * Math.max(0f, (lids - 0.25f) / 0.75f));
            if (alpha > 3) c.fill(x, upper, Math.min(handle, x + 4), lower, alpha << 24 | LIGHT);
        }
    }

    private void drawFace(Canvas c) {
        int y = fieldY() + 36, x = left + 7;
        int open = Math.max(2, Math.round(11 * lids));
        int pupilX = Math.round(3.5f + 3.5f * lookX), pupilY = Math.round(3.5f + 3.5f * lookY);
        for (int eye = 0; eye < 2; eye++) {
            int ex = x + eye * 13, ey = y + 11 - open;
            c.fill(ex, ey, ex + 11, y + 11, 0xFFFFFFFF);
            c.fill(ex + pupilX, Math.max(ey, y + pupilY), ex + pupilX + 4, Math.max(ey + 2, y + pupilY + 4), 0xFF000000);
        }
        c.fill(x + 6, y + 15, x + 18, y + 17, 0xFFFFFFFF);
    }

    /** The blades that stay, plus two that close in on the middle as the second plane goes away. */
    private void plant(Canvas c, int i, int ground) {
        long bits = bits(i);
        // Plants shrink towards the horizon, like the real thing.
        float scale = (1f - 0.55f * i / PLANTS) * shownHeight[i] / LodProfile.HEIGHTS;
        int tall = Math.round((17 + (bits >> 12 & 7)) * scale);
        if (tall < 2) return;
        int x = left + plantX(i);
        int sway = Math.sin(time * 1.7f + i * 0.35f) > 0.3 ? 1 : 0;
        int color = mix(0xFF9BEA86, LIT, shownLight[i]), tip = mix(color, 0xFFFFFFFF, shownLight[i]);

        blade(c, x, ground, tall, sway, color, tip);
        blade(c, x - 2, ground, tall * 2 / 3, sway, color, tip);
        blade(c, x + 2, ground, tall * 3 / 4, sway, color, tip);
        int extra = Math.round(tall * 0.5f * shownSpread[i] / LodProfile.SPREADS);
        if (extra > 1) {
            blade(c, x - 1, ground, extra, 0, color, tip);
            blade(c, x + 1, ground, extra + 1, 0, color, tip);
        }
        if (flower(i) && tall > 5) {
            int fy = ground - tall - 1, fx = x + sway;
            c.fill(fx - 1, fy, fx + 2, fy + 3, PETALS[(int) (bits >> 16 & 3)]);
            c.fill(fx, fy + 1, fx + 1, fy + 2, 0xFFFFFFFF);
        }
    }

    private static void blade(Canvas c, int x, int ground, int tall, int sway, int color, int tip) {
        int bend = tall / 2;
        c.fill(x, ground - bend, x + 1, ground, color);
        c.fill(x + sway, ground - tall, x + sway + 1, ground - bend, color);
        c.fill(x + sway, ground - tall, x + sway + 1, ground - tall + 1, tip);
    }

    private void slider(Canvas c, int id, String value, float fraction) {
        int y = sliderY(id), x = sliderX();
        c.text(labels[id], left + 10, y + 5, mix(MUTED, TEXT, focus == id ? 1f : glow[id]));
        c.text(value, x - 8 - c.textWidth(value), y + 5, TEXT);
        c.fill(x, y + 7, x + SLIDER, y + 11, INSET);
        int knob = x + Math.round(fraction * SLIDER);
        c.fill(x, y + 7, knob, y + 11, ACCENT);
        int size = 2 + Math.round(glow[id]);
        c.fill(knob - size, y + 9 - size - 2, knob + size + 1, y + 9 + size + 2, mix(ACCENT, TEXT, Math.max(glow[id], focus == id ? 0.4f : 0f)));
    }

    private static void box(Canvas c, int x, int y, int width, int color) {
        c.fill(x, y, x + width, y + 16, color);
    }

    private static void centered(Canvas c, String label, int x, int y, int color) {
        c.text(label, x + (columnWidth() - c.textWidth(label)) / 2, y + 4, color);
    }

    private void chip(Canvas c, int column) {
        int id = KINDS + column, x = columnX(column), y = kindsY();
        c.fill(x, y + 2, x + 10, y + 12, mix(INSET, LINE, glow[id]));
        int half = Math.round(4 * on[id]);
        if (half > 0) c.fill(x + 5 - half, y + 7 - half, x + 5 + half, y + 7 + half, ACCENT);
        c.text(labels[id], x + 15, y + 3, mix(MUTED, TEXT, on[id]));
    }

    private void toggle(Canvas c) {
        int right = left + WIDTH - 10, y = top + 4;
        c.fill(right - 22, y, right, y + 12, mix(mix(INSET, LINE, glow[ENABLED]), ACCENT, on[ENABLED]));
        int knob = right - 20 + Math.round(10 * on[ENABLED]);
        c.fill(knob, y + 2, knob + 8, y + 10, mix(MUTED, 0xFFFFFFFF, on[ENABLED]));
        c.text(labels[ENABLED], right - 28 - c.textWidth(labels[ENABLED]), y + 2, mix(MUTED, TEXT, on[ENABLED]));
    }

    // ---- input ----

    /** Left click. True when it hit something. */
    public boolean press(double mouseX, double mouseY) {
        int id = controlAt(mouseX, mouseY);
        if (id == NONE) return false;
        stale = true;
        if (id <= HIDE) {
            dragging = focus = id;
            return drag(mouseX);
        }
        if (id < KINDS) {
            config.apply(Config.Preset.values()[id - PRESETS]);
        } else if (id == KINDS) {
            config.grass = !config.grass;
        } else if (id == KINDS + 1) {
            config.flowers = !config.flowers;
        } else if (id == KINDS + 2) {
            config.otherPlants = !config.otherPlants;
        } else if (id == ENABLED) {
            config.enabled = !config.enabled;
        } else {
            close.run();
            if (id == BENCHMARK) benchmark.run();
        }
        return true;
    }

    /** Right click: back to the default value. */
    public boolean restore(double mouseX, double mouseY) {
        int id = controlAt(mouseX, mouseY);
        if (id < DETAIL || id > HIDE) return false;
        Config defaults = new Config();
        if (id == DETAIL) config.detailDistance = defaults.detailDistance;
        if (id == FAR) config.farDetail = defaults.farDetail;
        if (id == HIDE) config.hideDistance = defaults.hideDistance;
        focus = id;
        return stale = true;
    }

    public boolean scroll(double mouseX, double mouseY, double amount) {
        int id = controlAt(mouseX, mouseY);
        if (id < DETAIL || id > HIDE || amount == 0) return false;
        focus = id;
        return step(amount > 0 ? 1 : -1);
    }

    /** GLFW key codes: left and right change the focused value, up and down move the focus. */
    public boolean key(int key) {
        switch (key) {
            case 262: return step(1);
            case 263: return step(-1);
            case 264: focus = (focus + 1) % 3; return true;
            case 265: focus = (focus + 2) % 3; return true;
            default: return false;
        }
    }

    private boolean step(int direction) {
        if (focus == DETAIL) {
            config.detailDistance = clamp(config.detailDistance + 8 * direction, Config.MIN_DETAIL, Config.MAX_DETAIL);
        } else if (focus == FAR) {
            config.farDetail = clamp(config.farDetail + 5 * direction, Config.MIN_FAR, 100);
        } else {
            // "Never" sits after the largest distance.
            int current = config.hideDistance == 0 ? Config.MAX_HIDE : config.hideDistance;
            int next = clamp(current + 16 * direction, 32, Config.MAX_HIDE);
            config.hideDistance = next == Config.MAX_HIDE ? 0 : next;
        }
        return stale = true;
    }

    public boolean dragging() {
        return dragging != NONE;
    }

    public boolean drag(double mouseX) {
        if (dragging == NONE) return false;
        stale = true;
        if (dragging == DETAIL) {
            float blocks = blocksAt((float) (mouseX - left - FACE) / FIELD_WIDTH);
            config.detailDistance = clamp(Math.round(blocks / 8) * 8, Config.MIN_DETAIL, Config.MAX_DETAIL);
            return true;
        }
        float f = Math.max(0f, Math.min(1f, (float) (mouseX - sliderX()) / SLIDER));
        if (dragging == FAR) {
            config.farDetail = clamp(Math.round((Config.MIN_FAR + f * (100 - Config.MIN_FAR)) / 5) * 5, Config.MIN_FAR, 100);
        } else {
            int blocks = Math.round(f * Config.MAX_HIDE / 16) * 16;
            config.hideDistance = f >= 0.98f ? 0 : Math.max(32, blocks);
        }
        return true;
    }

    public void release() {
        dragging = NONE;
    }

    private int controlAt(double x, double y) {
        if (inside(x, y, left, fieldY(), WIDTH, FIELD_HEIGHT)) return DETAIL;
        if (inside(x, y, left + WIDTH - 100, top, 95, fieldY() - top)) return ENABLED;
        for (int id = FAR; id <= HIDE; id++) {
            if (inside(x, y, sliderX() - 4, sliderY(id), SLIDER + 8, ROW)) return id;
        }
        for (int i = 0; i < 3; i++) {
            if (inside(x, y, columnX(i), presetsY(), columnWidth(), 16)) return PRESETS + i;
            if (inside(x, y, columnX(i), kindsY(), columnWidth(), 14)) return KINDS + i;
        }
        if (inside(x, y, columnX(0), footerY(), columnWidth(), 16)) return BENCHMARK;
        if (inside(x, y, columnX(2), footerY(), columnWidth(), 16)) return DONE;
        return NONE;
    }

    private boolean isOn(int id) {
        if (id == KINDS) return config.grass;
        if (id == KINDS + 1) return config.flowers;
        if (id == KINDS + 2) return config.otherPlants;
        return id == ENABLED ? config.enabled : id >= PRESETS && id < KINDS && preset() == id - PRESETS;
    }

    private int preset() {
        if (config.matches(Config.Preset.QUALITY)) return 0;
        if (config.matches(Config.Preset.BALANCED)) return 1;
        return config.matches(Config.Preset.PERFORMANCE) ? 2 : NONE;
    }

    // ---- layout ----

    /** The field is not linear: the first blocks matter most, so they get more room. */
    private static float blocksAt(float position) {
        float p = Math.max(0f, Math.min(1f, position));
        return p * p * FIELD_BLOCKS;
    }

    private static float positionOf(int blocks) {
        return (float) Math.sqrt(blocks / FIELD_BLOCKS);
    }

    private float fraction(int id) {
        if (id == DETAIL) return positionOf(config.detailDistance);
        if (id == FAR) return (config.farDetail - Config.MIN_FAR) / (float) (100 - Config.MIN_FAR);
        return config.hideDistance == 0 ? 1f : config.hideDistance / (float) Config.MAX_HIDE;
    }

    private static long bits(int plant) {
        return Lod.mix(plant * 31L + 7);
    }

    private static boolean flower(int plant) {
        return (bits(plant) >> 8 & 7) == 0;
    }

    private static int plantX(int plant) {
        return FACE + 4 + plant * 5;
    }

    private int fieldY() {
        return top + 20;
    }

    private int groundY() {
        return fieldY() + FIELD_HEIGHT - 13;
    }

    private int presetsY() {
        return fieldY() + FIELD_HEIGHT + 6;
    }

    private int sliderX() {
        return left + WIDTH - 14 - SLIDER;
    }

    private int sliderY(int id) {
        return presetsY() + 19 + (id - FAR) * ROW;
    }

    private int kindsY() {
        return sliderY(HIDE) + ROW + 2;
    }

    private int hintY() {
        return kindsY() + 18;
    }

    private int footerY() {
        return top + HEIGHT - 22;
    }

    private static int columnWidth() {
        return (WIDTH - 20 - 8) / 3;
    }

    private int columnX(int column) {
        return left + 10 + column * (columnWidth() + 4);
    }

    private static boolean inside(double x, double y, int bx, int by, int width, int height) {
        return x >= bx && x < bx + width && y >= by && y < by + height;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int mix(int a, int b, float t) {
        if (t <= 0f) return a;
        if (t >= 1f) return b;
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = a >>> shift & 255, to = b >>> shift & 255;
            result |= Math.round(from + (to - from) * t) << shift;
        }
        return result;
    }
}
