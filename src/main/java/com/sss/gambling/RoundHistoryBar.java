package com.sss.gambling;

import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import static com.sss.gambling.GamblingNetwork.*;
import static com.sss.gambling.GamblingTheme.*;

final class RoundHistoryBar {
    private static final int MAX_CHIPS = 12, GAP = 3, HEIGHT = 16;
    private List<Result> results = List.of();
    private int game = -1;
    private long changed;

    void accept(State previous, State next, long now) {
        if (previous == null || previous.played() == next.played() || next.history().isEmpty()) return;
        changed = now;
        game = -1;
    }

    List<Component> draw(GuiGraphics g, Font font, State state, int section, int left, int top, int width,
                         int mx, int my, long now, boolean animate) {
        if (state == null || width < 18) return List.of();
        if (game != section) {
            game = section;
            results = state.history().stream().filter(result -> result.game() == section)
                    .filter(result -> result.game() != UPGRADER || result.detail() >= 2)
                    .filter(result -> result.game() != CRASH || result.detail() >= 0)
                    .limit(MAX_CHIPS).toList();
        }
        if (results.isEmpty()) return List.of();
        int widest = 21;
        for (Result result : results) widest = Math.max(widest, font.width(label(result)) + 8);
        int chip = Math.min(width, widest), pitch = chip + GAP;
        int count = Math.min(results.size(), (width + GAP) / pitch);
        if (count == 0) return List.of();
        int begin = left + width - (count * pitch - GAP);
        boolean recentGame = !state.history().isEmpty() && state.history().get(0).game() == section;
        float offset = animate && recentGame ? (float) (pitch * (1 - ease((now - changed) / 165.0))) : 0;
        Result hovered = null;
        g.enableScissor(begin, top, left + width, top + HEIGHT);
        try {
            for (int i = 0; i < count; i++) {
                Result result = results.get(count - 1 - i);
                float x = begin + i * pitch + offset;
                GamblingShapes.rect(g, x, top, chip, HEIGHT, HEIGHT / 2f, color(result));
                String text = font.plainSubstrByWidth(label(result), chip - 4);
                g.drawString(font, text, (int) (x + (chip - font.width(text)) / 2f), top + 4, textColor(result), false);
                if (mx >= Math.max(begin, x) && mx < x + chip && my >= top && my < top + HEIGHT) hovered = result;
            }
        } finally {
            g.disableScissor();
        }
        return hovered == null ? List.of() : tooltip(hovered);
    }

    private static String label(Result result) {
        return switch (result.game()) {
            case CRASH -> result.detail() < 0 ? "—" : multiple(result.detail() / 100.0);
            case ROULETTE -> Integer.toString(result.detail());
            case UPGRADER -> result.detail() < 2 ? "—"
                    : String.format(Locale.ROOT, "%.2f%%", (result.detail() - 2) / 10_000.0);
            case MINES -> minesLabel(result);
            default -> multiple((double) result.payout() / result.wager());
        };
    }

    static String minesLabel(Result result) {
        double value = result.minesMultiplier();
        return Double.isNaN(value) ? "—" : multiple(value);
    }

    private static String multiple(double value) {
        return String.format(Locale.ROOT, "%.2f×", value);
    }

    private static int color(Result r) {
        var theme = palette();
        return r.outcome() > 0 ? theme.winSurface() : r.outcome() < 0 ? theme.lossSurface() : theme.raised();
    }

    private static int textColor(Result r) {
        var theme = palette();
        return r.outcome() > 0 ? theme.winChipText() : r.outcome() < 0 ? theme.lossChipText() : theme.raisedText();
    }

    private static List<Component> tooltip(Result r) {
        String outcome = r.outcome() > 0 ? "success" : r.outcome() == 0 ? "round.even" : "loss";
        Component detail = switch (r.game()) {
            case ROULETTE -> t("round.number", label(r));
            case UPGRADER -> r.detail() < 2 ? t("round.unknown") : t("chance", label(r));
            default -> t("round.multiplier", label(r));
        };
        List<Component> lines = new ArrayList<>();
        lines.add(t("round.wager", GamblingScreen.format(r.wager())));
        lines.add(t("round.result", t(outcome)));
        lines.add(detail);
        if (r.game() == ROULETTE) lines.add(t("round.multiplier", multiple((double) r.payout() / r.wager())));
        lines.add(t("round.paid", GamblingScreen.format(r.payout())));
        lines.add(t("net", GamblingScreen.signed(java.math.BigInteger.valueOf(r.payout() - r.wager()))));
        return lines;
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("gambling." + key, args);
    }
}

