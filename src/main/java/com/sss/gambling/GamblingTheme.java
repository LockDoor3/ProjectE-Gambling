package com.sss.gambling;

import net.minecraft.client.gui.GuiGraphics;

final class GamblingTheme {
    static final int BACKGROUND = 0xFF0B1420, PANEL = 0xFF142536, MUTED = 0xFF24384B;
    static final int BLUE = 0xFF2478E5, ACCENT = 0xFF63B5FF, TEXT = 0xFFE1EDFF;
    static final int SECONDARY = 0xFF91A9C1, LOSS = 0xFFDB8993;
    static final int GAP = 8, TRANSITION = 250;

    static double ease(double progress) {
        return 1 - Math.pow(1 - Math.max(0, Math.min(1, progress)), 3);
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h, int color) {
        GamblingShapes.rect(g, x, y, w, h, Math.min(w, h) >= 30 ? GamblingShapes.PANEL : GamblingShapes.BUTTON, color);
    }

    static int mix(int from, int to, float t) {
        int color = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            color |= Math.round(a + (b - a) * t) << shift;
        }
        return color;
    }

    private GamblingTheme() {}
}


