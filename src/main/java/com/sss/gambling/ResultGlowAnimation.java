package com.sss.gambling;

final class ResultGlowAnimation {
    static final int DURATION = 500;
    private long started;
    private int game;
    private int color;

    void start(GamblingNetwork.Result result, long now) {
        game = result.game();
        started = now;
        color = result.outcome() > 0 ? 0xFF70DCA0 : result.outcome() < 0 ? 0xFFFF697D : GamblingTheme.ACCENT;
    }

    int color() { return color; }

    float amount(int game, long now, boolean animated) {
        return !animated || this.game != game || started == 0 ? 0 : intensity(now - started);
    }

    static float intensity(long elapsed) {
        if (elapsed < 0 || elapsed >= DURATION) return 0;
        if (elapsed < 100) return (float) GamblingTheme.ease(elapsed / 100.0);
        if (elapsed <= 200) return 1;
        double remaining = (DURATION - elapsed) / 300.0;
        return (float) (remaining * remaining * (3 - 2 * remaining));
    }
}

