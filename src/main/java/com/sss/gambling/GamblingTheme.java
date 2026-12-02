package com.sss.gambling;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

final class GamblingTheme {
    static final int GAP = 8, TRANSITION = 250;

    static GamblingPalette palette() {
        return GamblingConfig.GUI_THEME.get();
    }

    static double ease(double progress) {
        return 1 - Math.pow(1 - Math.max(0, Math.min(1, progress)), 3);
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h, int color) {
        GamblingShapes.rect(g, x, y, w, h, Math.min(w, h) >= 30 ? GamblingShapes.PANEL : GamblingShapes.BUTTON, color);
    }

    static void insetPanel(GuiGraphics g, int x, int y, int w, int h, int color) {
        var theme = palette();
        if (theme.flat()) {
            float radius = Math.min(w, h) >= 30 ? GamblingShapes.PANEL : GamblingShapes.BUTTON;
            GamblingShapes.outline(g, x, y, w, h, radius, theme.border, theme.inset());
        } else {
            panel(g, x, y, w, h, color);
        }
    }

    static int mix(int from, int to, float t) {
        return GamblingPalette.mix(from, to, t);
    }

    static void drawText(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.drawString(font, text, x, y, color, palette() != GamblingPalette.WHITE);
    }

    static void drawText(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        drawText(g, font, text.getVisualOrderText(), x, y, color);
    }

    static void drawText(GuiGraphics g, Font font, FormattedCharSequence text, int x, int y, int color) {
        g.drawString(font, text, x, y, color, palette() != GamblingPalette.WHITE);
    }

    static void drawCentered(GuiGraphics g, Font font, String text, int x, int y, int color) {
        drawText(g, font, text, x - font.width(text) / 2, y, color);
    }

    static void drawCentered(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        drawText(g, font, text, x - font.width(text) / 2, y, color);
    }

    private GamblingTheme() {}
}


