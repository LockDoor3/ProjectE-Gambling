package com.sss.gambling;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class GamblingButton extends Button {
    private static final String[][] ICONS = {
            {"...##...", "..#..#..", ".#....#.", "#......#", ".#....#.", ".#.##.#.", ".#.##.#.", ".######."},
            {"....####", "......##", ".....#.#", "..#.#...", ".#.#....", "#.......", "#.......", "########"},
            {".######.", "#..##..#", "#..##..#", "###..###", "###..###", "#..##..#", "#..##..#", ".######."},
            {"...##...", "..####..", ".##..##.", "##.##.##", "...##...", "...##...", "...##...", "..####.."},
            {"#..#..#.", "........", ".#..#..#", "........", "#..#..#.", "........", ".#..#..#", "........"},
            {".######.", "#..#...#", "#..#...#", "#..###.#", "#......#", "#......#", "#......#", ".######."},
            {"......##", "......##", "...##.##", "...##.##", "##.##.##", "##.##.##", "##.##.##", "########"},
            {"..####..", ".#....#.", "##.##.##", "#.#..#.#", "#.#..#.#", "##.##.##", ".#....#.", "..####.."}
    };
    private final boolean primary;
    private int icon = -1;
    private int tileColor;
    private boolean mineTile;
    private boolean raised;
    private boolean fitLabel;
    private Component description;
    private float navigation;
    private float selection;
    private float press;
    private long pressedAt;
    private long last = Util.getMillis();
    private long pulseAt;
    private int pulseDuration;
    private float hover;

    GamblingButton(int x, int y, int w, int h, Component label, boolean primary, OnPress action) {
        super(x, y, w, h, label, action, DEFAULT_NARRATION);
        this.primary = primary;
    }

    void setIcon(int icon) {
        this.icon = icon;
    }

    void raised() { raised = true; }

    void fitLabel() { fitLabel = true; }

    void card(int icon, Component description) {
        setIcon(icon);
        this.description = description;
    }

    void setTileColor(int color) { tileColor = color; mineTile = true; }

    void navigation(float strength) { navigation = strength; }

    void selected(boolean value) { selection = value ? 1 : 0; }

    void depress(long now) { pressedAt = now; }

    @Override public void onPress() {
        depress(Util.getMillis());
        super.onPress();
    }

    void pulse(long now, int duration) { pulseAt = now; pulseDuration = duration; }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
        long now = Util.getMillis();
        boolean animated = true;
        float dt = animated ? (float) -Math.expm1(-(now - last) / 46.0) : 1;
        hover += ((active && isHoveredOrFocused() ? 1 : 0) - hover) * dt;
        if (raised) navigation += ((active ? selection : 0) - navigation) * dt;
        press += ((animated && pressedAt != 0 && now - pressedAt < 70 ? 1 : 0) - press) * dt;
        last = now;
        int base = tileColor != 0 ? tileColor : active && primary ? GamblingTheme.BLUE : GamblingTheme.MUTED;
        int color = GamblingTheme.mix(base, GamblingTheme.ACCENT, active ? hover * 0.36f : 0);
        float glow = animated && pulseAt != 0 && now - pulseAt < pulseDuration
                ? (float) Math.sin(Math.PI * (now - pulseAt) / (double) pulseDuration) : 0;
        int depth = icon >= 0 || raised ? 3 : mineTile ? 4 : 0;
        if (icon >= 0 || raised) {
            float highlight = navigation;
            int surface = GamblingTheme.mix(GamblingTheme.mix(0xFF263D50, 0xFF225C96, highlight), GamblingTheme.ACCENT, hover * .13f);
            GamblingShapes.raised(g, getX(), getY(), width, height, 5, depth, press * (depth - 0.5f),
                    GamblingTheme.mix(0xFF162633, 0xFF123C69, highlight), surface,
                    GamblingTheme.mix(surface, GamblingTheme.ACCENT, .07f + highlight * .10f));
        } else if (mineTile) {
            boolean highlighted = tileColor == 0xFF173B32;
            int key = highlighted ? 0xFF71E6AF : 0xFFFF697D;
            int surface = GamblingTheme.mix(GamblingTheme.mix(base, 0xFF324F66, hover), key, glow * .30f);
            if (glow > 0) GamblingShapes.rect(g, getX() - 0.8f, getY() - .8f, width + 1.6f, height + 1.6f,
                    width * .12f + 1, GamblingMesh.alpha(key, (int) (100 * glow)));
            GamblingShapes.raised(g, getX(), getY(), width, height, width * .12f, depth, press * 3,
                    highlighted || !active ? GamblingTheme.mix(0xFF1A2B3A, base, .45f) : 0xFF1A2B3A,
                    surface, GamblingTheme.mix(surface, GamblingTheme.TEXT, .055f));
        } else GamblingTheme.panel(g, getX(), getY(), width, height, color);
        var font = Minecraft.getInstance().font;
        int textY = getY() + (height - depth - 8) / 2 + Math.round(press * Math.max(0, depth - 1));
        int textColor = active ? raised ? GamblingTheme.mix(0xFFBBCDDD, GamblingTheme.TEXT, Math.max(hover, navigation))
                : GamblingTheme.TEXT : GamblingTheme.SECONDARY;
        boolean fit = raised || mineTile || fitLabel;
        String label = icon < 0 && fit ? getMessage().getString()
                : font.plainSubstrByWidth(getMessage().getString(), width - (icon < 0 ? 8 : 23));
        if (icon < 0) {
            if (glow > 0) {
                g.pose().pushPose();
                g.pose().translate(getX() + width / 2f, textY + 4, 0);
                float zoom = 1 + glow * 0.38f;
                g.pose().scale(zoom, zoom, 1);
                g.drawCenteredString(font, label, 0, -4, GamblingTheme.TEXT);
                g.pose().popPose();
                return;
            }
            if (fit && font.width(label) > width - 2) {
                float fitted = (width - 2) / (float) font.width(label);
                g.pose().pushPose();
                g.pose().translate(getX() + width / 2f, textY + 4, 0);
                g.pose().scale(fitted, fitted, 1);
                g.drawCenteredString(font, label, 0, -4, textColor);
                g.pose().popPose();
            } else g.drawCenteredString(font, label, getX() + width / 2, textY, textColor);
            return;
        }
        int iconColor = GamblingTheme.mix(0xFF7896B1, 0xFFB6E7FF, Math.max(navigation, hover * .65f));
        if (navigation > 0.1f) {
            int haze = GamblingMesh.alpha(GamblingTheme.ACCENT, (int) (24 * navigation));
            GamblingShapes.rect(g, getX() + 3, textY - 1, 12, 10, 4, haze);
            g.drawString(font, label, getX() + 18, textY + 1, haze, false);
        }
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                if (ICONS[icon][row].charAt(col) == '#') {
                    int px = getX() + 5 + col;
                    g.fill(px, textY + row, px + 1, textY + row + 1, iconColor);
                }
            }
        }
        if (description == null) {
            g.drawString(font, label, getX() + 18, textY,
                    GamblingTheme.mix(0xFFBBCDDD, GamblingTheme.TEXT, Math.max(navigation, hover * .7f)));
        } else {
            g.drawString(font, label, getX() + 20, textY - 5, GamblingTheme.TEXT);
            g.drawString(font, font.plainSubstrByWidth(description.getString(), width - 42),
                    getX() + 20, textY + 5, GamblingTheme.SECONDARY);
            g.drawString(font, "›", getX() + width - 13, textY, GamblingTheme.ACCENT);
        }
    }
}


