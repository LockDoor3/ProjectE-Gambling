package com.sss.gambling;

import java.math.BigInteger;
import java.math.BigDecimal;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import com.mojang.blaze3d.systems.RenderSystem;
import moze_intel.projecte.gameObjs.gui.GUITransmutation;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.common.ModConfigSpec;

import static com.sss.gambling.GamblingNetwork.*;
import static com.sss.gambling.GamblingTheme.*;

final class GamblingScreen extends Screen {
    private int rouletteDuration = 2000;
    private static final int HISTORY_ROW = 22;
    private int upgradeDuration = 2000;
    private static final int UPGRADE_RESULT_HOLD = 1600;
    private static final long CASE_SPIN_SOUND_INTERVAL_MS = 70;
    private static final String[] UPGRADE_GRADES = {"very_low", "low", "medium", "high", "very_high"};
    private static final int ROULETTE_POCKETS = 37;
    private static final int[] CRASH_GRID_STEPS = {1, 2, 5, 10, 20, 25, 50, 100, 200, 250};
    private static final String[] SECTIONS = {"home", "crash", "roulette", "upgrader", "mines", "cases", "history", "stats", "settings"};
    private static final String[] CHOICES = {"even", "odd", "zero", "dozen.first", "dozen.second", "dozen.third"};
    private static final int[] UPGRADE_PRESETS = {15, 20, 50, 100};
    private static final int[] CHANCES = {30, 50, 70}, AUTO_PRESETS = {120, 150, 200, 500, 1000};
    private static final int[] MINE_PRESETS = {1, 3, 5, 10}, MINE_INTERVALS = {1000, 750, 500};
    private static final String[] MINE_SPEEDS = {"slow", "normal", "fast"};
    private static final int ACTION_HEIGHT = 20, ACTION_INSET = 6;
    private static final int HISTORY = 6, STATS = 7, SETTINGS = 8;
    private final GUITransmutation parent;
    private final long opened = Util.getMillis();
    private long closing, changed = opened, polled, received, sent, balanceAt;
    private BigInteger balanceFrom = BigInteger.ZERO, balanceTo = BigInteger.ZERO;
    private int section, choice, scroll;
    private int x, y, w, h, side, body, bodyWidth, bottom;
    private String wagerText = "", targetText = "", message = "";
    private State state;
    private State visible;
    private final RoundReveal roundReveal = new RoundReveal();
    private CrashPlayback crashPlayback;
    private final BigWinParticles bigWinParticles = new BigWinParticles();
    private List<Result> historyByTime = List.of();
    private SimpleSoundInstance resultSound;
    private SimpleSoundInstance caseSpinSound;
    private long caseSpinSoundAt = -1;
    private final ResultGlowAnimation resultGlow = new ResultGlowAnimation();
    private EditBox wager, target;
    private EditBox autoField;
    private GamblingButton play;
    private GamblingButton autoToggle;
    private final MineAutoOpen mineAuto = new MineAutoOpen();
    private EditBox mineOpenField;
    private GamblingButton mineOpenToggle, mineOpenAction;
    private final GamblingButton[] mineOpenPresets = new GamblingButton[MINE_PRESETS.length];
    private final GamblingButton[] mineOpenSpeeds = new GamblingButton[MINE_SPEEDS.length];
    private boolean mineOpenEnabled;
    private String mineOpenCount = "3";
    private int mineOpenSpeed = 1;
    private long mineVisualReadyAt;
    private BetAmountControl betAmount;
    private final GamblingButton[] filters = new GamblingButton[CASES + 1];
    private final GamblingButton[] chanceButtons = new GamblingButton[CHANCES.length];
    private final GamblingButton[] upgradeButtons = new GamblingButton[UPGRADE_PRESETS.length];
    private final GamblingButton[] rouletteChoices = new GamblingButton[CHOICES.length];
    private final GamblingButton[] autoButtons = new GamblingButton[AUTO_PRESETS.length];
    private int selectedChance = -1;
    private final GamblingButton[] mineTiles = new GamblingButton[GamblingRules.MINE_CELLS];
    private final GamblingButton[] navigation = new GamblingButton[SECTIONS.length];
    private final RoundHistoryBar roundHistory = new RoundHistoryBar();
    private final CasesView casesView = new CasesView();
    private final GamblingButton[] caseChoices = new GamblingButton[CasesRules.Difficulty.ALL.size()];
    private final GamblingButton[] caseSpeeds = new GamblingButton[GamblingConfig.CasesSpeed.values().length];
    private CasesRules.Difficulty caseDifficulty = CasesRules.Difficulty.EASY;
    private GamblingConfig.CasesSpeed requestedCaseSpeed;
    private boolean caseDrops, caseWasLocked, crashPlaybackWasLocked, crashSkipButton;
    private int previousSection;
    private int historyFilter;
    private int statsFilter, casesStatsTab, casesStatsScroll, casesStatsMaxScroll;
    private int settingsScroll, settingsExtent, settingsHeading, themeHeading, casesQualityHeading;
    private final List<SettingRow> settingsRows = new ArrayList<>();
    private record SettingRow(AbstractWidget control, List<FormattedCharSequence> note) {}
    private float navIndicatorY = Float.NaN, navIndicatorFrom;
    private List<FormattedCharSequence> tooltipLines = List.of();
    private ClientTooltipPositioner tooltipPositioner = DefaultTooltipPositioner.INSTANCE;
    private boolean tooltipFromFocus;
    private CasesTooltip casesTooltip;
    private int mineCount = 3;
    private MineSlider mineSlider;
    private HistorySlider historySlider;
    private Result lastCrash;
    private int rouletteOutcome = -1, rouletteStart, rouletteTravel;
    private long rouletteSpinAt;
    private Result rouletteCard;
    private long rouletteShownAt, rouletteHiddenAt;
    private long upgradeSpinAt;
    private long dialFrame, crashFrame, crashColorAt;
    private double upgradeChanceAtBet, dialChance, dialPointer = 0.5, spinFrom, spinTo;
    private boolean upgradeWon, crashWasRunning;
    private double crashVisual = 100, crashCeiling = 5;
    private int crashColorFrom = palette().accentText(), crashColorTo = crashColorFrom;

    GamblingScreen(GUITransmutation parent) {
        super(Component.literal("Project Gambling"));
        this.parent = parent;
    }

    private static Component t(String key, Object... values) {
        return Component.translatable("gambling." + key, values);
    }

    @Override
    protected void init() {
        w = Math.min(600, width - 12);
        h = Math.min(340, height - 12);
        x = (width - w) / 2;
        y = (height - h) / 2;
        side = Math.min(103, w / 3);
        body = x + side + 2 * GAP;
        bodyWidth = x + w - GAP - body;
        bottom = y + h - 14;
        rebuild();
        request(STATUS);
    }

    private void rebuild() {
        if (wager != null) wagerText = wager.getValue();
        if (target != null) targetText = target.getValue();
        wager = target = null;
        autoField = null;
        mineOpenField = null;
        betAmount = null;
        play = null;
        mineSlider = null;
        historySlider = null;
        settingsRows.clear();
        clearWidgets();
        setFocused(null);
        button(x + w - 27, y + 7, 19, 18, Component.literal("×"), false, this::onClose)
                .setTooltip(Tooltip.create(t("close")));
        int rowHeight = Math.min(24, (h - 62) / SECTIONS.length);
        for (int i = 0; i < SECTIONS.length; i++) {
            int index = i;
            int row = i < HISTORY ? y + 38 + rowHeight * i
                    : y + h - 12 - rowHeight * (SECTIONS.length - i);
            var nav = button(x + GAP + 3, row, side - 6, rowHeight - 2,
                    t(SECTIONS[i]), section == i, () -> {
                        if (index == HISTORY) openHistory(0);
                        else select(index);
                    });
            nav.setIcon(i);
            navigation[i] = nav;
            nav.setTooltip(Tooltip.create(t(SECTIONS[i])));
        }
        if (section == SETTINGS) buildSettings();
        if (section == 0) {
            int stride = Math.min(42, (h - 127) / CASES);
            for (int game = CRASH; game <= CASES; game++) {
                int index = game;
                button(body + 8, y + 76 + (game - CRASH) * stride, bodyWidth - 16, stride - 3,
                        t(SECTIONS[game]), false, () -> select(index))
                        .card(game, t("card." + SECTIONS[game]));
            }
        }
        if (section == HISTORY || section == STATS) buildFilters();
        if (section == HISTORY) {
            historySlider = addRenderableWidget(new HistorySlider(body + bodyWidth - 16, y + 83, historyRows() * HISTORY_ROW - 3));
            historySlider.sync();
        }
        if (section < CRASH || section > CASES) return;
        button(body + bodyWidth - 26, y + 39, 17, 17, Component.literal("↶"), false, () -> openHistory(section))
                .setTooltip(Tooltip.create(t("history")));
        if (section == CRASH || section == MINES) {
            int right = crashControlsX(), rightWidth = body + bodyWidth - 8 - right;
            betAmount = new BetAmountControl(right + 7, y + 71, rightWidth - 14);
            play = button(right + 7, actionY(), rightWidth - 14, ACTION_HEIGHT, t("play"), true,
                    () -> {
                        if (section == CRASH && crashSkipButton) {
                            crashPlayback = null;
                            updatePlay();
                        } else {
                            request(section == MINES ? (mineBoard().active() ? MINE_CASH_OUT : MINES) : (running() ? CASH_OUT : CRASH));
                        }
                    });
            play.fitLabel();
            if (section == MINES) {
                buildMines(right, rightWidth);
                buildMineAutoControls();
            } else buildAutoControls();
        } else if (section == CASES) {
            buildCases();
        } else if (section == ROULETTE) {
            int left = body + 8, room = bodyWidth - 16;
            int betWidth = (room - 6) * 42 / 100;
            int right = left + betWidth + 6, rightWidth = room - betWidth - 6;
            betAmount = new BetAmountControl(left, bottom - 41, betWidth);
            int choiceWidth = (rightWidth - 4) / 3;
            for (int i = 0; i < CHOICES.length; i++) {
                int index = i;
                var option = raisedButton(right + i % 3 * (choiceWidth + 2), rouletteChoicesY() + i / 3 * 18,
                        choiceWidth, 17, t(CHOICES[i]), () -> { choice = index; updatePlay(); });
                option.setTooltip(Tooltip.create(t(CHOICES[i])));
                rouletteChoices[i] = option;
            }
            play = button(right, bottom - 23, rightWidth, 18, t("play"), true, () -> request(ROULETTE));
        } else {
            int right = crashControlsX() + 7, room = body + bodyWidth - 15 - right;
            betAmount = new BetAmountControl(right, y + 70, room);
            target = input(right, y + 117, room, "target", targetText);
            for (int i = 0; i < CHANCES.length; i++) {
                int index = i;
                chanceButtons[i] = raisedButton(right + quickOffset(room, 3, i), upgradeChanceY(), quickWidth(room, 3),
                        upgradeRowHeight(), Component.literal(CHANCES[i] + "%"), () -> applyChance(index));
            }
            for (int i = 0; i < UPGRADE_PRESETS.length; i++) {
                int multiplier = UPGRADE_PRESETS[i];
                String label = multiplier == 15 ? "×1.5" : "×" + multiplier / 10;
                upgradeButtons[i] = raisedButton(right + quickOffset(room, 4, i), upgradeChanceY() + upgradeRowHeight() + 2, quickWidth(room, 4),
                        upgradeRowHeight(), Component.literal(label), () -> applyUpgradePreset(multiplier));
            }
            play = button(right, bottom - 23, room, 18, t("play"), true, () -> request(UPGRADER));
        }
        updatePlay();
    }

    private int actionY() { return bottom - ACTION_INSET - ACTION_HEIGHT; }

    private void buildCases() {
        int right = crashControlsX() + 7, room = body + bodyWidth - 15 - right;
        betAmount = new BetAmountControl(right, y + 71, room);
        for (var difficulty : CasesRules.Difficulty.ALL) {
            int i = difficulty.ordinal();
            var label = t(difficulty.key());
            caseChoices[i] = raisedButton(right + quickOffset(room, caseChoices.length, i), casesDifficultyY(),
                    quickWidth(room, caseChoices.length), h < 240 ? 15 : 18, label, () -> {
                        if (stakeLocked()) return;
                        caseDifficulty = difficulty;
                        updatePlay();
                    });
            caseChoices[i].fitLabel();
            caseChoices[i].setTooltip(Tooltip.create(label));
        }
        var speeds = GamblingConfig.CasesSpeed.values();
        boolean twoRows = casesSpeedTwoRows(room);
        int basicWidth = twoRows ? (room - 2) / 2 : (room - 4) * 28 / 100;
        int left = right;
        for (var speed : speeds) {
            var label = t("cases.settings.speed." + speed.name().toLowerCase(Locale.ROOT));
            boolean longLabel = speed == GamblingConfig.CasesSpeed.VERY_FAST;
            int rowY = casesSpeedY() - (twoRows && !longLabel ? 19 : 0);
            int buttonX = twoRows && longLabel ? right : left;
            int width = longLabel ? right + room - buttonX : basicWidth;
            var button = raisedButton(buttonX, rowY, width, twoRows ? 17 : 19, label, () -> {
                if (stakeLocked()) return;
                GamblingConfig.CASES_SPEED.set(speed);
                GamblingConfig.CLIENT_SPEC.save();
                updatePlay();
            });
            button.wrapLabel();
            button.setTooltip(Tooltip.create(label));
            int index = speed.ordinal();
            button.navigation(GamblingConfig.CASES_SPEED.get() == speed ? 1 : 0);
            caseSpeeds[index] = button;
            left += width + 2;
        }
        var drops = raisedButton(right, actionY() - 21, room, 17, t("cases.drops"), () -> {
            setFocused(null);
            caseDrops = true;
        });
        drops.fitLabel();
        play = button(right, actionY(), room, ACTION_HEIGHT, t("cases.open"), true,
                () -> request(CASES, caseDifficulty.ordinal()));
        play.fitLabel();
    }

    private int casesDifficultyY() { return y + (h < 240 ? 119 : 121); }

    private int casesSpeedY() { return actionY() - 42; }

    private boolean casesSpeedTwoRows(int room) {
        return room < 114 && casesSpeedY() - 30 >= casesDifficultyY() + (h < 240 ? 15 : 18) + 3;
    }
    private int rouletteChoicesY() { return bottom - 59; }
    private int upgradeCardHeight() { return h < 250 ? 20 : 26; }
    private int upgradeRowHeight() { return h < 250 ? 14 : 19; }
    private int upgradeChanceY() { return y + 140 + upgradeCardHeight(); }

    private void buildFilters() {
        int bw = (bodyWidth - 16 - CASES * 2) / (CASES + 1);
        boolean stats = section == STATS;
        for (int game = 0; game <= CASES; game++) {
            int index = game;
            var name = t(game == 0 ? "history.all" : SECTIONS[game]);
            var filter = raisedButton(body + 8 + game * (bw + 2), y + 58, bw, 19, name, () -> {
                if (!stats) openHistory(index);
                else if (statsFilter != index) { statsFilter = index; casesStatsScroll = 0; rebuild(); }
            });
            filters[game] = filter;
            filter.setTooltip(Tooltip.create(name));
        }
        if (stats && statsFilter == CASES) {
            int width = bodyWidth - 16;
            String[] tabs = {"cases.stats.overview", "cases.stats.rarity", "cases.stats.difficulty"};
            for (int i = 0; i < tabs.length; i++) {
                int tab = i;
                int left = width * i / tabs.length, right = width * (i + 1) / tabs.length;
                var name = t(tabs[i]);
                var button = raisedButton(body + 8 + left, y + 81, right - left - 2, 17, name, () -> {
                    casesStatsTab = tab;
                    casesStatsScroll = 0;
                    rebuild();
                });
                button.selected(casesStatsTab == i);
                button.navigation(casesStatsTab == i ? 1 : 0);
                button.setTooltip(Tooltip.create(name));
            }
        }
        updateFilters();
    }

    private void updateFilters() {
        int selected = section == STATS ? statsFilter : historyFilter;
        for (int i = 0; i < filters.length; i++) {
            if (filters[i] != null) filters[i].selected(selected == i);
        }
    }

    private int settingsTop() { return y + 58; }
    private int settingsBottom() { return y + h - 13; }
    private int settingsMaxScroll() { return Math.max(0, settingsExtent - (settingsBottom() - settingsTop())); }

    private void buildSettings() {
        int x = body + 8, width = bodyWidth - 22, top = settingsTop() - settingsScroll;
        var sounds = new GamblingButton(x, top, width, 20, t(GamblingConfig.RESULT_SOUNDS.get() ? "sound.on" : "sound.off"),
                true, b -> {
            var option = GamblingConfig.RESULT_SOUNDS;
            option.set(!option.get());
            if (!option.get()) stopResultSound();
            GamblingConfig.CLIENT_SPEC.save();
            b.setMessage(t(option.get() ? "sound.on" : "sound.off"));
        });
        int row = setting(sounds, "settings.sound.hint");
        var spin = new GamblingButton(x, row, width, 18, casesSpinSoundLabel(), false, b -> {
            var option = GamblingConfig.CASES_SPIN_SOUND;
            option.set(!option.get());
            if (!option.get()) stopCaseSpinSound();
            GamblingConfig.CLIENT_SPEC.save();
            b.setMessage(casesSpinSoundLabel());
        });
        spin.fitLabel();
        spin.visible = row + spin.getHeight() > settingsTop() && row < settingsBottom();
        settingsRows.add(new SettingRow(addWidget(spin), List.of()));
        row += spin.getHeight() + 5;
        row = setting(new SettingSlider(x, row, width, GamblingConfig.RESULT_VOLUME, 0, 100, "settings.volume"), "settings.volume.hint");
        settingsHeading = row;
        row += font.lineHeight + 6;
        row = setting(new SettingSlider(x, row, width, GamblingConfig.ROULETTE_DURATION, 10, 30, "roulette"), "settings.roulette.hint");
        row = setting(new SettingSlider(x, row, width, GamblingConfig.UPGRADE_DURATION, 10, 30, "upgrader"), "settings.upgrader.hint");
        casesQualityHeading = row;
        row = casesSetting(x, row + font.lineHeight + 4, width, "quality", GamblingConfig.CasesQuality.values(), GamblingConfig.CASES_QUALITY);
        themeHeading = row;
        row += font.lineHeight + 6;
        var themes = GamblingPalette.values();
        int available = width - (themes.length - 1) * 3;
        for (int i = 0; i < themes.length; i++) {
            var theme = themes[i];
            int left = available * i / themes.length;
            int buttonWidth = available * (i + 1) / themes.length - left;
            var choice = new GamblingButton(x + left + i * 3, row, buttonWidth, 29,
                    t("settings.theme." + theme.key()), false, b -> {
                if (palette() == theme) return;
                GamblingConfig.GUI_THEME.set(theme);
                GamblingConfig.CLIENT_SPEC.save();
            });
            choice.themePreview(theme);
            choice.visible = row + choice.getHeight() > settingsTop() && row < settingsBottom();
            settingsRows.add(new SettingRow(addWidget(choice), List.of()));
        }
        row += 32;
        settingsExtent = row - top;
        if (settingsScroll > settingsMaxScroll()) {
            settingsScroll = settingsMaxScroll();
            rebuild();
        }
    }

    private static Component casesSpinSoundLabel() {
        return t("settings.cases_spin_sound", t(GamblingConfig.CASES_SPIN_SOUND.get() ? "auto.on" : "auto.off"));
    }

    private <E extends Enum<E>> int casesSetting(int x, int row, int width, String key, E[] values,
                                                  ModConfigSpec.EnumValue<E> option) {
        for (int i = 0; i < values.length; i++) {
            E value = values[i];
            int left = width * i / values.length, right = width * (i + 1) / values.length;
            var button = new GamblingButton(x + left, row, right - left - 3, 18,
                    t("cases.settings." + key + "." + value.name().toLowerCase(Locale.ROOT)), false, b -> {
                option.set(value);
                GamblingConfig.CLIENT_SPEC.save();
                rebuild();
            });
            button.raised();
            button.selected(option.get() == value);
            button.navigation(option.get() == value ? 1 : 0);
            button.visible = row + button.getHeight() > settingsTop() && row < settingsBottom();
            settingsRows.add(new SettingRow(addWidget(button), List.of()));
        }
        return row + 24;
    }

    private int setting(AbstractWidget control, String key) {
        var note = font.split(t(key), control.getWidth() - 8);
        settingsRows.add(new SettingRow(addWidget(control), note));
        control.visible = control.getY() + control.getHeight() > settingsTop() && control.getY() < settingsBottom();
        return control.getY() + control.getHeight() + 4 + note.size() * (font.lineHeight + 2) + 7;
    }

    private void buildMines(int right, int rightWidth) {
        mineSlider = addRenderableWidget(new MineSlider(right + 7, y + 109, rightWidth - 14));
        int left = body + 8, top = y + 58;
        int boardWidth = right - 6 - left;
        int available = Math.min(boardWidth - 6, autoY() - 7 - top);
        int gap = Math.max(3, Math.min(7, available / 21));
        int cell = Math.min(40, (available - 4 * gap) / 5);
        int pitch = cell + gap;
        int extent = 5 * cell + 4 * gap;
        int startX = left + (boardWidth - extent) / 2;
        int startY = top + (autoY() - 6 - top - extent) / 2;
        for (int i = 0; i < mineTiles.length; i++) {
            int index = i;
            mineTiles[i] = button(startX + i % 5 * pitch, startY + i / 5 * pitch, cell, cell,
                    Component.empty(), false, () -> {
                        if (!mineAuto.active()) request(MINE_REVEAL, index);
                    });
        }
    }

    private final class MineSlider extends AbstractSliderButton {
        MineSlider(int x, int y, int width) {
            super(x, y, width, 18, Component.empty(), (mineCount - 1) / 23.0);
            updateMessage();
        }

        @Override protected void updateMessage() { setMessage(t("mines.count", mineCount)); }

        @Override protected void applyValue() {
            mineCount = 1 + (int) Math.round(value * 23);
            updateMessage();
        }

        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            panel(g, getX(), getY(), width, height, palette().card);
            int trackX = getX() + 8, trackY = getY() + height - 6, trackWidth = width - 16;
            int end = trackX + (int) Math.round(trackWidth * value);
            g.fill(trackX, trackY, trackX + trackWidth, trackY + 2, palette().background);
            g.fill(trackX, trackY, end, trackY + 2, palette().motionFill());
            panel(g, end - 3, trackY - 2, 7, 6, active ? palette().accent : palette().secondaryText());
            GamblingTheme.drawCentered(g, font, getMessage(), getX() + width / 2, getY() + 2, palette().text);
        }

        void sync() {
            value = (mineCount - 1) / 23.0;
            updateMessage();
        }
    }

    private MineBoard mineBoard() { return visible == null ? MineBoard.EMPTY : visible.mines(); }

    private final class SettingSlider extends AbstractSliderButton {
        private final ModConfigSpec.IntValue option;
        private final int min, max;
        private final Component label;
        private double displayed;
        private long painted;

        SettingSlider(int x, int y, int width, ModConfigSpec.IntValue option, int min, int max, String label) {
            super(x, y, width, 24, t(label), (option.get() - min) / (double) (max - min));
            this.option = option;
            this.min = min;
            this.max = max;
            this.label = t(label);
            displayed = value;
            updateMessage();
        }

        private Component measure() {
            return min == 0 ? Component.literal(option.get() + "%")
                    : t("settings.seconds", String.format(Locale.ROOT, "%.1f", option.get() / 10.0));
        }

        @Override protected void updateMessage() {
            if (option != null) setMessage(label.copy().append(" ").append(measure()));
        }

        @Override protected void applyValue() {
            option.set(min + (int) Math.round(value * (max - min)));
        }

        @Override public void onRelease(double x, double y) {
            super.onRelease(x, y);
            GamblingConfig.CLIENT_SPEC.save();
        }

        @Override public boolean keyPressed(int key, int scan, int modifiers) {
            int step = switch (key) {
                case org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT, org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN -> -1;
                case org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, org.lwjgl.glfw.GLFW.GLFW_KEY_UP -> 1;
                default -> 0;
            };
            if (step == 0) return super.keyPressed(key, scan, modifiers);
            int next = Math.max(min, Math.min(max, option.get() + step));
            value = (next - min) / (double) (max - min);
            applyValue();
            updateMessage();
            GamblingConfig.CLIENT_SPEC.save();
            return true;
        }

        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            long now = Util.getMillis();
            double target = (option.get() - min) / (double) (max - min);
            displayed += (target - displayed) * -Math.expm1(-(now - painted) / 60.0);
            painted = now;
            panel(g, getX(), getY(), width, height, palette().card);
            String units = measure().getString();
            int space = font.width(units);
            draw(g, label.getString(), getX() + 7, getY() + 4, palette().text, width - space - 19);
            GamblingTheme.drawText(g, font, units, getX() + width - space - 7, getY() + 4, palette().accentText());
            float trackX = getX() + 8, trackY = getY() + 17, track = width - 16;
            float filled = (float) (track * displayed);
            GamblingShapes.rect(g, trackX, trackY, track, 3, 1.5f, palette().background);
            if (filled > 0) GamblingShapes.rect(g, trackX, trackY, filled, 3, 1.5f, palette().motionFill());
            if (isHoveredOrFocused()) GamblingShapes.glow(g, trackX + filled - 3, trackY - 2, 7, 7, 4, palette().accent, .55f);
            GamblingShapes.rect(g, trackX + filled - 3, trackY - 2, 7, 7, 4, palette().accentText());
        }
    }

    private void drawSettings(GuiGraphics g, int mx, int my, float partial) {
        int left = body + 8, right = body + bodyWidth - 7;
        int top = settingsTop(), bottom = settingsBottom();
        g.enableScissor(left - 1, top, right, bottom);
        try {
            GamblingTheme.drawText(g, font, t("settings.speed"), left, settingsHeading, palette().accentText());
            GamblingTheme.drawText(g, font, t("settings.theme"), left, themeHeading, palette().accentText());
            draw(g, t("cases").getString() + " · " + t("cases.settings.quality").getString(),
                    left, casesQualityHeading, palette().accentText(), right - left);
            for (var row : settingsRows) {
                var widget = row.control();
                widget.render(g, mx, my >= top && my < bottom ? my : -1, partial);
                int textY = widget.getY() + widget.getHeight() + 4;
                for (var line : row.note()) {
                    GamblingTheme.drawText(g, font, line, left + 4, textY, palette().secondaryText());
                    textY += font.lineHeight + 2;
                }
            }
        } finally {
            g.disableScissor();
        }
        if (settingsMaxScroll() != 0) {
            int track = bottom - top;
            int thumb = Math.max(12, track * track / settingsExtent);
            panel(g, right - 4, top, 4, track, palette().background);
            int offset = (track - thumb) * settingsScroll / settingsMaxScroll();
            panel(g, right - 4, top + offset, 4, thumb, palette().secondaryText());
        }
    }

    private List<Result> filteredHistory() {
        if (visible == null) return List.of();
        return historyFilter == 0 ? historyByTime : historyByTime.stream().filter(r -> r.game() == historyFilter).toList();
    }

    private void openHistory(int filter) {
        historyFilter = filter;
        if (section != HISTORY) select(HISTORY);
        else {
            scroll = 0;
            historySlider.sync();
            updateFilters();
        }
    }

    private int maxScroll() {
        return Math.max(0, filteredHistory().size() - historyRows());
    }

    private final class HistorySlider extends AbstractSliderButton {
        HistorySlider(int x, int y, int height) {
            super(x, y, 8, height, t("history.scroll"), 0);
        }

        @Override protected void updateMessage() {}

        @Override protected void applyValue() { scroll = (int) Math.round(value * maxScroll()); }

        void sync() {
            int max = maxScroll();
            scroll = Math.min(scroll, max);
            active = max > 0;
            value = active ? (double) scroll / max : 0;
        }

        private int thumb() {
            return !active ? height : Math.max(12, height * historyRows() / filteredHistory().size());
        }

        private void move(double mouseY) {
            value = Math.max(0, Math.min(1, (mouseY - getY() - thumb() / 2.0) / Math.max(1, height - thumb())));
            applyValue();
        }

        @Override public void onClick(double mx, double my) { move(my); }
        @Override protected void onDrag(double mx, double my, double dx, double dy) { move(my); }

        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            panel(g, getX(), getY(), width, height, palette().background);
            int start = getY() + (int) Math.round(value * (height - thumb()));
            panel(g, getX() + 1, start, width - 2, thumb(), isHoveredOrFocused() && active ? palette().accent : palette().border);
        }
    }

    private GamblingButton button(int x, int y, int w, int h, Component label, boolean primary, Runnable action) {
        return addRenderableWidget(new GamblingButton(x, y, w, h, label, primary, button -> action.run()));
    }

    private GamblingButton raisedButton(int x, int y, int w, int h, Component label, Runnable action) {
        var button = button(x, y, w, h, label, false, action);
        button.raised();
        return button;
    }

    private static int quickOffset(int width, int count, int index) {
        int pitch = quickWidth(width, count) + 2;
        return (width + 2 - pitch * count) / 2 + index * pitch;
    }

    private static int quickWidth(int width, int count) { return (width + 2) / count - 2; }

    private final class BetAmountControl {
        private final GamblingButton[] quick = new GamblingButton[3];

        BetAmountControl(int x, int y, int width) {
            wager = input(x, y, width, "stake", wagerText);
            Component[] labels = {Component.literal("½"), Component.literal("2×"), t("max")};
            for (int i = 0; i < quick.length; i++) {
                int mode = i;
                quick[i] = raisedButton(x + quickOffset(width, 3, i), y + 21, quickWidth(width, 3),
                        15, labels[i], () -> change(mode));
                quick[i].setTooltip(Tooltip.create(labels[i]));
            }
        }

        private void change(int mode) {
            if (state == null || stakeLocked()) return;
            long max = panelWagerLimit();
            if (max < state.limits().min()) return;
            long amount = number(wager);
            long next = mode == 0 ? amount / 2 : mode == 2 || amount > max / 2 ? max : amount * 2;
            wager.setValue(Long.toString(Math.max(state.limits().min(), Math.min(max, next))));
        }

        void refresh(boolean locked) {
            wager.setEditable(!locked);
            for (var button : quick) button.active = !locked && state != null && panelWagerLimit() >= state.limits().min();
        }
    }

    private EditBox input(int x, int y, int w, String name, String text) {
        return input(x, y, w, name, text, false);
    }

    private EditBox input(int x, int y, int w, String name, String text, boolean multiplier) {
        EditBox box = new EditBox(font, x + 6, y + 5, w - 12, 9, t(name)) {
            @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                var theme = palette();
                GamblingShapes.outline(g, x, y, w, 19, GamblingShapes.INPUT,
                        isFocused() ? theme.accent : theme.inputBorder(), theme.input);
                super.renderWidget(theme.flat() ? new GamblingInputGraphics(g, theme) : g, mx, my, partial);
            }
        };
        box.setBordered(false);
        box.setMaxLength(multiplier ? 7 : 18);
        box.setFilter(value -> value.matches(multiplier ? "[0-9.,]*" : "[0-9.,kKmMbBtT]*"));
        if (palette() != GamblingPalette.BLUE) {
            box.setTextColor(palette().text);
            box.setTextColorUneditable(palette().secondaryText());
            box.setHint(t(name).copy().withStyle(style -> style.withColor(palette().secondaryText() & 0xFFFFFF)));
        } else {
            box.setHint(t(name));
        }
        box.setTooltip(Tooltip.create(t(name)));
        box.setValue(text);
        box.setResponder(value -> {
            if (multiplier && !stakeLocked()) {
                int accepted = GamblingRules.parseCrashAutoTarget(value);
                if (accepted > 0) autoTarget().set(accepted);
            }
            updatePlay();
        });
        return addRenderableWidget(box);
    }

    private void select(int index) {
        if (section == index) return;
        if (section == CASES) {
            casesView.leave();
            stopCaseSpinSound();
        }
        mineAuto.stop();
        previousSection = section;
        navIndicatorFrom = Float.isNaN(navIndicatorY) ? navigation[section].getY() : navIndicatorY;
        section = index;
        scroll = 0;
        changed = Util.getMillis();
        rebuild();
        navigation[section].depress(changed);
    }

    private static long number(EditBox box) {
        return box == null ? 0 : GamblingRules.parseEmc(box.getValue());
    }

    private int crashControlsX() {
        return body + bodyWidth - 8 - Math.min(145, Math.max(88, bodyWidth / 3));
    }

    private long panelWagerLimit() {
        if (state == null) return 0;
        return balanceTo.min(BigInteger.valueOf(state.limits().max())).max(BigInteger.ZERO).longValue();
    }

    private boolean stakeLocked() {
        return running() || mineBoard().active() || sent != 0 || roundReveal.pending() != null
                || casesView.locked(Util.getMillis()) || crashPlaying(Util.getMillis());
    }

    private int autoY() { return bottom - (section == MINES ? 77 : 55); }

    private ModConfigSpec.BooleanValue autoEnabled() {
        return GamblingConfig.CRASH_AUTO;
    }

    private ModConfigSpec.IntValue autoTarget() {
        return GamblingConfig.CRASH_AUTO_TARGET;
    }

    private static String autoText(int target) {
        return BigDecimal.valueOf(target, 2).stripTrailingZeros().toPlainString();
    }

    private void buildAutoControls() {
        int left = body + 8, width = crashControlsX() - left - 6, top = autoY();
        int inset = left + 5, inner = width - 10;
        int inputWidth = Math.max(22, (inner - 12) / 2);
        int toggleWidth = inner - inputWidth - 12;
        autoToggle = raisedButton(inset, top + 13, toggleWidth, 17, t("auto"), () -> {
            var option = autoEnabled();
            option.set(!option.get());
            GamblingConfig.CLIENT_SPEC.save();
            updatePlay();
        });
        autoToggle.setTooltip(Tooltip.create(t("auto.hint")));
        autoField = input(inset + inner - inputWidth - 8, top + 12, inputWidth, "auto.target",
                autoText(autoTarget().get()), true);
        for (int i = 0; i < AUTO_PRESETS.length; i++) {
            int preset = AUTO_PRESETS[i];
            autoButtons[i] = raisedButton(inset + quickOffset(inner, 5, i), top + 33, quickWidth(inner, 5),
                    18, Component.literal(autoText(preset) + "×"), () -> {
                        autoField.setValue(autoText(preset));
                        GamblingConfig.CLIENT_SPEC.save();
                    });
        }
    }

    private void buildMineAutoControls() {
        int left = body + 13, width = crashControlsX() - left - 11, top = autoY();
        int toggleWidth = Math.min(51, width / 3);
        mineOpenToggle = raisedButton(left + width - toggleWidth, top + 4, toggleWidth, 15, t("auto.off"), () -> {
            mineOpenEnabled = !mineOpenEnabled;
            if (!mineOpenEnabled) mineAuto.stop();
            updatePlay();
        });
        int field = Math.max(23, width / 5);
        mineOpenField = input(left, top + 20, field, "mines.auto.count", mineOpenCount);
        mineOpenField.setMaxLength(2);
        mineOpenField.setFilter(text -> text.matches("[0-9]*"));
        mineOpenField.setResponder(text -> {
            mineOpenCount = text;
            updatePlay();
        });
        int presets = width - field - 3;
        for (int i = 0; i < MINE_PRESETS.length; i++) {
            int count = MINE_PRESETS[i];
            mineOpenPresets[i] = raisedButton(left + field + 3 + quickOffset(presets, 4, i), top + 21,
                    quickWidth(presets, 4), 17, Component.literal(Integer.toString(count)),
                    () -> mineOpenField.setValue(Integer.toString(count)));
        }
        for (int i = 0; i < MINE_SPEEDS.length; i++) {
            int index = i;
            mineOpenSpeeds[i] = raisedButton(left + quickOffset(width, 3, i), top + 41, quickWidth(width, 3), 15,
                    t("mines.auto." + MINE_SPEEDS[i]), () -> { mineOpenSpeed = index; updatePlay(); });
        }
        mineOpenAction = button(left, top + 59, width, 16, t("mines.auto.open", 0), true, () -> {
            if (mineAuto.active()) mineAuto.stop();
            else {
                var board = mineBoard();
                if (board.active() && sent == 0 && mineOpenEnabled) {
                    mineAuto.start(mineOpenAmount(), closedCells(board), MINE_INTERVALS[mineOpenSpeed], Util.getMillis());
                }
            }
            updatePlay();
        });
        mineOpenAction.fitLabel();
    }

    private static int closedCells(MineBoard board) {
        return GamblingRules.MINE_CELLS - Integer.bitCount(board.revealed());
    }

    private int mineOpenAmount() {
        if (mineOpenCount.isEmpty()) return 0;
        return Math.min(25, Integer.parseInt(mineOpenCount));
    }

    private void tickMineAuto(long now) {
        if (section != MINES || closing != 0 || !mineOpenEnabled || state == null || !state.mines().active()) {
            mineAuto.stop();
            return;
        }
        if (sent != 0 || roundReveal.pending() != null || now < mineVisualReadyAt) return;
        int cell = mineAuto.next(state.mines().revealed(), now, ThreadLocalRandom.current());
        if (cell >= 0) request(MINE_REVEAL, cell);
    }

    private void applyChance(int index) {
        long amount = GamblingRules.upgradeTarget(number(wager), CHANCES[index], state.limits().rtp());
        if (amount == 0) return;
        selectedChance = index;
        target.setValue(Long.toString(amount));
    }

    private void applyUpgradePreset(int multiplier) {
        long stake = number(wager);
        if (!stakeLocked() && stake > 0 && stake <= GamblingRules.MAX_AMOUNT) {
            selectedChance = -1;
            target.setValue(Long.toString(stake * multiplier / 10));
        }
    }

    private void request(int action) {
        request(action, action == MINES ? mineCount : choice);
    }

    private void request(int action, int selection) {
        long now = Util.getMillis();
        if (closing != 0 || minecraft.getConnection() == null) return;
        if (action != STATUS && (state == null || sent != 0 || roundReveal.pending() != null
                || casesView.locked(now) || crashPlaying(now))) return;
        if (action >= CRASH && action <= CASES && !state.betReady()) return;
        long chosen = action == UPGRADER ? number(target) : 0;
        if (action == CRASH) {
            chosen = autoEnabled().get() ? GamblingRules.parseCrashAutoTarget(autoField.getValue()) : 0;
            if (!GamblingRules.validAutoTarget(chosen)) return;
            GamblingConfig.CLIENT_SPEC.save();
        }
        if (action == CASES) requestedCaseSpeed = GamblingConfig.CASES_SPEED.get();
        if (action == MINE_CASH_OUT) mineAuto.stop();
        if (action == ROULETTE) {
            rouletteHiddenAt = now;
        }
        if (action == STATUS) polled = now;
        else {
            sent = now;
            message = "";
        }
        if (action == UPGRADER) {
            upgradeChanceAtBet = GamblingRules.upgradeChance(number(wager), number(target), state.limits().rtp());
        }
        GamblingNetwork.request(new Request(action, parent.getMenu().containerId, state == null ? EMPTY : state.token(),
                number(wager), chosen, selection));
        updatePlay();
    }

    void accept(State incoming) {
        if (closing != 0 || incoming.menu() != parent.getMenu().containerId) return;
        long now = Util.getMillis();
        State previous = state;
        if (previous != null && incoming.played() < previous.played()) return;
        if (incoming.crashTime() >= 0 && (previous == null || previous.crashTime() < 0)) {
            crashPlayback = null;
            crashFrame = 0;
        }
        Result latest = incoming.history().isEmpty() ? null : incoming.history().get(0);
        if (previous == null) {
            roundReveal.sync(incoming.history());
            casesView.show(lastResult(incoming, CASES));
            var previousSpin = lastResult(incoming, ROULETTE);
            if (previousSpin != null) {
                rouletteOutcome = previousSpin.detail();
                rouletteCard = previousSpin;
            }
        } else if (latest != null && roundReveal.pending() == null
                && (previous.history().isEmpty() || !latest.id().equals(previous.history().get(0).id()))) {
            stageResult(latest, now);
        }
        if (!incoming.status().equals("ready")) {
            sent = 0;
            message = incoming.status().equals("wait") ? "" : incoming.status();
            if (rouletteHiddenAt != 0 && !spinning(now) && roundReveal.pending() == null
                    && !List.of("result", "running").contains(message)) rouletteHiddenAt = 0;
        }
        boolean rejected = !List.of("ready", "running", "result").contains(incoming.status());
        mineAuto.confirm(incoming.mines().active(), incoming.mines().revealed(), rejected, now);
        state = incoming;
        if (incoming.mines().active()) mineCount = incoming.mines().count();
        received = now;
        if (roundReveal.pending() == null) present(incoming, now);
        else revealIfReady(now);
        updatePlay();
    }

    private void stageResult(Result result, long now) {
        var caseSpeed = requestedCaseSpeed == null ? GamblingConfig.CASES_SPEED.get() : requestedCaseSpeed;
        int duration = switch (result.game()) {
            case ROULETTE -> rouletteDuration = GamblingConfig.ROULETTE_DURATION.get() * 100;
            case UPGRADER -> upgradeDuration = GamblingConfig.UPGRADE_DURATION.get() * 100;
            case CASES -> caseSpeed.duration(CasesRules.SPIN_MS);
            case CRASH -> 0;
            default -> 180;
        };
        if (!roundReveal.stage(result, now + duration)) return;
        if (result.game() == CASES) {
            casesView.start(result, now, caseSpeed);
            requestedCaseSpeed = null;
        }
        if (result.game() == CRASH) {
            crashPlayback = result.crashCashout() && result.finalCrash() >= result.detail()
                    ? CrashPlayback.begin(now, section == CRASH && crashFrame != 0 ? crashVisual : result.detail(),
                            result.finalCrash()) : null;
        }
        if (result.game() == ROULETTE) {
            if (rouletteHiddenAt == 0) rouletteHiddenAt = now;
            rouletteStart = Math.max(0, rouletteOutcome);
            rouletteOutcome = result.detail();
            rouletteTravel = ROULETTE_POCKETS + Math.floorMod(rouletteOutcome - rouletteStart, ROULETTE_POCKETS);
            rouletteSpinAt = now;
        }
        if (result.game() == UPGRADER) {
            if (result.detail() >= 2) upgradeChanceAtBet = (result.detail() - 2) / 1_000_000.0;
            double fraction = ThreadLocalRandom.current().nextDouble(0.12, 0.88);
            upgradeWon = result.payout() > 0;
            double position = upgradeWon ? upgradeChanceAtBet * fraction
                    : upgradeChanceAtBet + (1 - upgradeChanceAtBet) * fraction;
            spinFrom = dialPointer;
            double delta = (0.5 - upgradeChanceAtBet / 2 + position) - spinFrom;
            spinTo = spinFrom + 2 + delta - Math.floor(delta);
            upgradeSpinAt = now;
        }
    }

    private void present(State snapshot, long now) {
        BigInteger balance = new BigInteger(snapshot.balance());
        if (visible == null || !balance.equals(balanceTo)) {
            balanceFrom = visible == null ? balance : animatedBalance(now);
            balanceTo = balance;
            balanceAt = now;
        }
        roundHistory.accept(visible, snapshot, now);
        if (section == MINES && mineBoard().active()) {
            int newlyRevealed = snapshot.mines().revealed() & ~mineBoard().revealed();
            if (newlyRevealed != 0) mineVisualReadyAt = now + MineAutoOpen.TILE_ANIMATION_MS;
            for (int i = 0; i < mineTiles.length; i++) {
                if ((newlyRevealed & (1 << i)) != 0) mineTiles[i].pulse(now, MineAutoOpen.TILE_ANIMATION_MS);
            }
            if (snapshot.mines().exploded() >= 0) mineTiles[snapshot.mines().exploded()].pulse(now, MineAutoOpen.TILE_ANIMATION_MS);
        }
        visible = snapshot;
        historyByTime = snapshot.history().stream().sorted(Comparator.comparingLong(Result::completedAt).reversed()).toList();
        lastCrash = lastResult(snapshot, CRASH);
        if (historySlider != null) historySlider.sync();
    }

    private void revealIfReady(long now) {
        if (closing != 0) return;
        var result = roundReveal.reveal(now, true);
        if (result == null) return;
        if (result.game() == CASES) stopCaseSpinSound();
        playResultSound(result);
        if (GamblingSounds.isBigWin(result.wager(), result.payout())) bigWinParticles.start(now);
        present(state, now);
        resultGlow.start(result, now);
        if (result.game() == ROULETTE) {
            rouletteCard = result;
            rouletteShownAt = now;
            rouletteHiddenAt = 0;
        }
        updatePlay();
    }

    private void playResultSound(Result result) {
        if (closing != 0 || !GamblingConfig.RESULT_SOUNDS.get() || GamblingConfig.RESULT_VOLUME.get() == 0) return;
        var sound = GamblingSounds.result(result.wager(), result.payout());
        if (sound == null) return;
        stopResultSound();
        resultSound = SimpleSoundInstance.forUI(sound.get(), 1, GamblingConfig.RESULT_VOLUME.get() / 100f);
        minecraft.getSoundManager().play(resultSound);
    }

    private void stopResultSound() {
        if (resultSound == null) return;
        minecraft.getSoundManager().stop(resultSound);
        resultSound = null;
    }

    private void playCaseSpinSound(long now) {
        int volume = GamblingConfig.RESULT_VOLUME.get();
        if (closing != 0 || !GamblingConfig.CASES_SPIN_SOUND.get() || volume == 0
                || caseSpinSoundAt >= 0 && now - caseSpinSoundAt < CASE_SPIN_SOUND_INTERVAL_MS) return;
        stopCaseSpinSound();
        caseSpinSoundAt = now;
        caseSpinSound = SimpleSoundInstance.forUI(GamblingSounds.SPIN.get(), 1, volume / 100f * .65f);
        minecraft.getSoundManager().play(caseSpinSound);
    }

    private void stopCaseSpinSound() {
        if (caseSpinSound == null) return;
        minecraft.getSoundManager().stop(caseSpinSound);
        caseSpinSound = null;
    }

    private boolean running() { return state != null && state.crashTime() >= 0; }

    private boolean crashPlaying(long now) { return crashPlayback != null && crashPlayback.playing(now); }

    private String betButtonText(String defaultKey) {
        return state != null && state.limits().allows(section) && !running() && !mineBoard().active()
                && (!state.betReady() || crashPlaying(Util.getMillis())) ? "bet.waiting" : defaultKey;
    }

    private static Result lastResult(State snapshot, int game) {
        return snapshot.history().stream().filter(result -> result.game() == game).findFirst().orElse(null);
    }

    private boolean spinning(long now) {
        return rouletteSpinAt != 0 && now - rouletteSpinAt < rouletteDuration;
    }

    private boolean upgradeSpinning(long now) {
        return upgradeSpinAt != 0 && now - upgradeSpinAt < upgradeDuration;
    }

    private long upgradeLimit(long stake) {
        return GamblingRules.upgradePayoutLimit(stake, state.limits().rtp());
    }

    private void updatePlay() {
        if (play == null) return;
        boolean locked = stakeLocked();
        long now = Util.getMillis();
        if (betAmount != null) betAmount.refresh(locked);
        boolean canSkipCrash = section == CRASH && crashPlaying(now);
        crashSkipButton = canSkipCrash;
        play.active = canSkipCrash || state != null && roundReveal.pending() == null && sent == 0 && !casesView.locked(now)
                && !crashPlaying(now)
                && (section == CRASH && running()
                || state.betReady() && !running() && !mineBoard().active() && state.limits().allows(section));
        play.setMessage(t(canSkipCrash ? "crash.skip" : section == CRASH && running() ? "cashout"
                : betButtonText(section == CASES ? "cases.open" : "play")));
        if (autoField != null) {
            boolean enabled = autoEnabled().get();
            boolean canChange = !locked && state != null;
            int selected = GamblingRules.parseCrashAutoTarget(autoField.getValue());
            autoToggle.active = canChange;
            autoToggle.selected(enabled);
            autoToggle.setMessage(t(enabled ? "auto.on" : "auto.off"));
            autoField.setEditable(canChange && enabled);
            for (int i = 0; i < autoButtons.length; i++) {
                autoButtons[i].active = canChange && enabled;
                autoButtons[i].selected(enabled && selected == AUTO_PRESETS[i]);
            }
            if (!canSkipCrash && !locked && enabled && state != null
                    && selected <= 0) {
                play.active = false;
                play.setTooltip(Tooltip.create(t("status.auto")));
            } else play.setTooltip(null);
        }
        if (section == MINES) {
            updateMines();
            return;
        }
        if (section == CASES) {
            for (int i = 0; i < caseChoices.length; i++) {
                caseChoices[i].active = !locked;
                caseChoices[i].selected(i == caseDifficulty.ordinal());
            }
            int selectedSpeed = GamblingConfig.CASES_SPEED.get().ordinal();
            for (int i = 0; i < caseSpeeds.length; i++) {
                caseSpeeds[i].active = !locked;
                caseSpeeds[i].selected(i == selectedSpeed);
            }
            if (state != null) {
                long stake = number(wager);
                play.active &= stake >= state.limits().min() && stake <= panelWagerLimit();
            }
            return;
        }
        if (section == ROULETTE) {
            for (int i = 0; i < rouletteChoices.length; i++) {
                rouletteChoices[i].active = !locked;
                rouletteChoices[i].selected(choice == i);
            }
            if (spinning(Util.getMillis())) play.active = false;
        }
        if (section == UPGRADER) {
            target.setEditable(!locked);
            for (var preset : upgradeButtons) preset.active = !locked;
            long stake = number(wager), payout = number(target);
            int match = -1;
            for (int i = 0; i < CHANCES.length; i++) {
                long preset = state == null ? 0 : GamblingRules.upgradeTarget(stake, CHANCES[i], state.limits().rtp());
                chanceButtons[i].active = !locked && preset > 0;
                if (preset > 0 && payout == preset && (match < 0 || i == selectedChance)) match = i;
            }
            selectedChance = match;
            for (int i = 0; i < CHANCES.length; i++) chanceButtons[i].selected(i == match);
        }
        if (section == UPGRADER && state != null) {
            long stake = number(wager), payout = number(target);
            play.active &= payout > stake && payout <= upgradeLimit(stake);
            play.active &= !upgradeSpinning(Util.getMillis());
        }
    }

    private void updateMines() {
        MineBoard board = mineBoard();
        mineSlider.active = !stakeLocked();
        if (board.active()) mineSlider.sync();
        if (board.active()) play.active = roundReveal.pending() == null && sent == 0 && board.revealed() != 0;
        String multiplier = board.wager() == 0 || board.active() && board.revealed() == 0
                ? "1.00×" : String.format(Locale.ROOT, "%.2f×", (double) board.payout() / board.wager());
        play.setMessage(board.active() ? t("mines.take", multiplier) : t(betButtonText("play")));
        if (board.active()) play.setTooltip(Tooltip.create(t(board.revealed() != 0 ? "cashout" : "status.mine_pick")));
        for (int i = 0; i < mineTiles.length; i++) {
            boolean safe = (board.revealed() & (1 << i)) != 0;
            boolean exploded = board.exploded() == i;
            boolean mine = (board.visibleMines() & (1 << i)) != 0;
            GamblingButton tile = mineTiles[i];
            tile.active = board.active() && !mineAuto.active() && roundReveal.pending() == null && sent == 0 && !safe;
            tile.setMessage(Component.literal(safe ? "+" : exploded ? "!" : mine ? "×" : ""));
            tile.setTileColor(safe ? palette().safeTile() : exploded ? palette().explodedTile() : mine ? palette().mineTile() : palette().raised());
        }
        boolean busy = mineAuto.active();
        int amount = board.active() ? Math.min(mineOpenAmount(), closedCells(board)) : mineOpenAmount();
        mineOpenToggle.setMessage(t(mineOpenEnabled ? "auto.on" : "auto.off"));
        mineOpenToggle.selected(mineOpenEnabled);
        mineOpenField.setEditable(mineOpenEnabled && !busy);
        for (int i = 0; i < mineOpenPresets.length; i++) {
            mineOpenPresets[i].active = mineOpenEnabled && !busy;
            mineOpenPresets[i].selected(mineOpenEnabled && mineOpenAmount() == MINE_PRESETS[i]);
        }
        for (int i = 0; i < mineOpenSpeeds.length; i++) {
            mineOpenSpeeds[i].active = mineOpenEnabled && !busy;
            mineOpenSpeeds[i].selected(mineOpenEnabled && mineOpenSpeed == i);
        }
        mineOpenAction.active = busy || mineOpenEnabled && board.active() && amount > 0
                && sent == 0 && roundReveal.pending() == null;
        mineOpenAction.setMessage(busy ? t("mines.auto.stop") : t("mines.auto.open", amount));
    }

    @Override
    public void tick() {
        long now = Util.getMillis();
        if (minecraft.player == null || minecraft.player.containerMenu != parent.getMenu()) {
            minecraft.setScreen(null);
            return;
        }
        revealIfReady(now);
        if (now - polled >= (sent != 0 && now - sent > 2000 ? 250 : running() ? 350 : 1000)) request(STATUS);
        tickMineAuto(now);
        boolean caseLocked = casesView.locked(now);
        if (caseWasLocked != caseLocked) {
            caseWasLocked = caseLocked;
            updatePlay();
        }
        boolean crashLocked = crashPlaying(now);
        if (crashPlaybackWasLocked != crashLocked) {
            crashPlaybackWasLocked = crashLocked;
            updatePlay();
        }
        if (rouletteSpinAt != 0 && !spinning(now)) {
            if (now - rouletteSpinAt >= rouletteDuration) rouletteSpinAt = 0;
            updatePlay();
        }
        if (upgradeSpinAt != 0 && !upgradeSpinning(now)) {
            if (now - upgradeSpinAt >= (upgradeDuration + UPGRADE_RESULT_HOLD)) upgradeSpinAt = 0;
            updatePlay();
        }
    }

    @Override
    public void resize(net.minecraft.client.Minecraft client, int width, int height) {
        parent.resize(client, width, height);
        super.resize(client, width, height);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        // Screen.render calls this before drawing widgets. The world blur is drawn earlier.
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        tooltipLines = List.of();
        casesTooltip = null;
        tooltipFromFocus = false;
        long now = Util.getMillis();
        revealIfReady(now);
        boolean anim = true;
        double progress = !anim ? (closing == 0 ? 1 : 0) : closing == 0
                ? ease((now - opened) / (double) TRANSITION)
                : 1 - ease((now - closing) / (double) TRANSITION);
        if (closing != 0 && progress == 0) {
            minecraft.setScreen(parent);
            return;
        }

        g.flush();
        renderBlurredBackground(partial);
        RenderSystem.enableDepthTest();

        g.pose().pushPose();
        g.pose().translate(0, 0, 500);
        g.fill(0, 0, width, height, (int)(180 * progress) << 24);
        g.pose().translate(width / 2f, height / 2f, 0);
        float scale = (float)(0.96 + 0.04 * progress);
        g.pose().scale(scale, scale, 1);
        g.pose().translate(-width / 2f, -height / 2f, 0);

        int fade = (int)(255 * progress) << 24;
        bigWinParticles.draw(g, now, x, y, w, h, width, height, progress);
        GamblingShapes.rect(g, x + 2, y + 3, w, h, GamblingShapes.WINDOW,
                GamblingMesh.alpha(palette().shadow(), (int)(palette().shadowOpacity() * progress)));
        GamblingShapes.rect(g, x, y, w, h, GamblingShapes.WINDOW, (palette().background & 0xFFFFFF) | fade);
        panel(g, x + GAP, y + 34, side, h - 42, (palette().sidebar() & 0xFFFFFF) | fade);
        panel(g, body, y + 34, bodyWidth, h - 42, (palette().panel & 0xFFFFFF) | fade);
        if (progress > 0.30) {
            int titleWidth = font.width(title);
            GamblingTheme.drawText(g, font, title, x + 10, y + 12, palette().text);
            int right = x + w - 33;
            int balanceWidth = Math.min(170, right - x - titleWidth - 22);
            int left = right - balanceWidth;
            GamblingShapes.outline(g, left, y + 7, balanceWidth, 18, GamblingShapes.INPUT, palette().border, palette().balanceSurface());
            BigInteger emc = animatedBalance(now);
            String balance = state == null ? "…" : EmcFormatter.format(emc, EmcFormatter.Mode.BALANCE, decimalComma()) + " EMC";
            centered(g, balance, left + balanceWidth / 2, y + 12, 1, balanceWidth - 10, palette().accent);
            if (state != null && mx >= left && mx < right && my >= y + 7 && my < y + 25) {
                exactTooltip(balanceTo, false);
            }
            int divider = y + h - 16 - 3 * Math.min(24, (h - 62) / SECTIONS.length);
            g.hLine(x + GAP + 8, x + GAP + side - 8, divider, palette().border);
            drawContent(g, now, anim, mx, my);
            if (section >= CRASH && section <= CASES) {
                int barLeft = body + 13 + font.width(t(SECTIONS[section]));
                int barWidth = body + bodyWidth - 30 - barLeft;
                var hovered = roundHistory.draw(g, font, visible, section, barLeft, y + 40, barWidth,
                        mx, my, now, anim, fade >>> 24);
                if (hovered != null) showRoundTooltip(hovered);
            }
            float nav = anim ? (float) ease((now - changed) / 155.0) : 1;
            for (int i = 0; i < navigation.length; i++) {
                navigation[i].navigation(i == section ? previousSection == section ? 1 : nav : i == previousSection ? 1 - nav : 0);
            }
            super.render(g, mx, my, partial);
            if (section == SETTINGS) drawSettings(g, mx, my, partial);
            var selected = navigation[section];
            navIndicatorY = previousSection == section || Float.isNaN(navIndicatorY)
                    ? selected.getY() : navIndicatorFrom + (selected.getY() - navIndicatorFrom) * nav;
            if (!palette().flat()) {
                GamblingShapes.rect(g, selected.getX() - 1, navIndicatorY + 2, 5, selected.getHeight() - 7,
                        2.5f, palette().navGlow());
                GamblingShapes.rect(g, selected.getX(), navIndicatorY + 3, 2, selected.getHeight() - 9, 1, palette().accent);
            }
        }
        g.pose().popPose();
        if (caseDrops) {
            flushOverlay(g);
            int item = casesView.drawDrops(g, font, width, height, caseDifficulty, mx, my);
            casesTooltip = item == -1 ? null : CasesTooltip.possibleDrop(caseDifficulty, item);
            tooltipLines = List.of();
        }
        if (casesTooltip != null || !tooltipLines.isEmpty()) drawTooltip(g, mx, my);
    }

    @Override
    public void setTooltipForNextRenderPass(List<FormattedCharSequence> lines, ClientTooltipPositioner positioner,
                                            boolean focused) {
        if (tooltipFromFocus && !focused) return;
        tooltipLines = lines;
        tooltipPositioner = positioner;
        tooltipFromFocus = focused;
    }

    private void drawTooltip(GuiGraphics g, int mx, int my) {
        flushOverlay(g);
        var info = casesTooltip;
        List<FormattedCharSequence> header = List.of();
        var lines = tooltipLines;
        int headerHeight = 0;
        if (info != null) {
            int wrap = Math.min(250, width - 22);
            var title = new ArrayList<>(font.split(CasesView.itemName(info.item()), wrap - 20));
            title.addAll(font.split(CasesView.rarity(info.item()).copy()
                    .withStyle(style -> style.withColor(CasesView.rarityText(info.item()))), wrap - 20));
            header = title;
            headerHeight = Math.max(19, header.size() * 11) + 6;
            lines = info.details().stream().flatMap(line -> font.split(line, wrap).stream()).toList();
        }
        int w = lines.stream().mapToInt(font::width).max().orElse(0);
        if (info != null) w = Math.max(w, 22 + header.stream().mapToInt(font::width).max().orElse(0));
        int h = headerHeight + lines.size() * 11 - 2;
        float scale = Math.min(1, Math.min((width - 16f) / Math.max(1, w), (height - 16f) / Math.max(1, h)));
        int fittedW = (int) Math.ceil(w * scale), fittedH = (int) Math.ceil(h * scale);
        var positioner = info == null ? tooltipPositioner : DefaultTooltipPositioner.INSTANCE;
        var position = positioner.positionTooltip(width, height, mx, my, fittedW, fittedH);
        int x = Math.max(5, Math.min(width - fittedW - 5, position.x()));
        int y = Math.max(5, Math.min(height - fittedH - 5, position.y()));
        g.pose().pushPose();
        try {
            g.pose().translate(x, y, 650);
            g.pose().scale(scale, scale, 1);
            int edge = info == null ? palette().tooltipBorder()
                    : mix(palette().tooltipBorder(), CasesView.border(info.item()), .44f);
            GamblingShapes.outline(g, -4, -4, w + 8, h + 8, 5, edge, palette().tooltip());
            if (info != null) {
                CasesView.item(g, info.item(), 1, 1);
                for (int i = 0; i < header.size(); i++) drawText(g, font, header.get(i), 22, i * 11, palette().text);
                g.hLine(0, w - 1, headerHeight - 4, edge);
            }
            for (int i = 0; i < lines.size(); i++) {
                GamblingTheme.drawText(g, font, lines.get(i), 0, headerHeight + i * 11, palette().text);
            }
            g.flush();
        } finally {
            g.pose().popPose();
        }
    }

    private static void flushOverlay(GuiGraphics g) {
        // Item models have their own depth offset. Complete their batches before starting the overlay.
        g.flush();
        boolean depthMask = org.lwjgl.opengl.GL11.glGetBoolean(org.lwjgl.opengl.GL11.GL_DEPTH_WRITEMASK);
        try {
            RenderSystem.depthMask(true);
            RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
        } finally {
            RenderSystem.depthMask(depthMask);
        }
    }

    private void drawContent(GuiGraphics g, long now, boolean anim, int mx, int my) {
        int left = body + 8, top = y + 44, room = bodyWidth - 16;
        double blend = anim ? ease((now - changed) / (double) TRANSITION) : 1;
        int text = mix(palette().secondaryText(), palette().text, (float) blend);
        if (section != 0) draw(g, t(SECTIONS[section]).getString(), left, top, text, room);

        if (section == 0) {
            drawHome(g, left, top, room);
        } else if (section == CRASH) {
            boolean running = running();
            Result cashout = !running && lastCrash != null && lastCrash.crashCashout() ? lastCrash : null;
            boolean crashed = !running && lastCrash != null && lastCrash.payout() == 0;
            int at = running ? Math.min(state.cap(), GamblingRules.crashAt(state.crashTime() + now - received))
                    : lastCrash != null && lastCrash.detail() >= 0 ? lastCrash.detail() : 100;
            int targetColor = crashed ? palette().loss() : cashout != null
                    ? palette().win() : palette().accentText();
            int color = crashColor(now, targetColor, anim);
            int right = crashControlsX(), panelWidth = left + room - right;
            int cardTop = top + 14;
            crashChart(g, left, cardTop, right - left - 6, autoY() - cardTop - 5, at, color, cashout, now, anim);
            insetPanel(g, right, cardTop, panelWidth, bottom - cardTop, palette().background);
            draw(g, t("stake").getString(), right + 7, cardTop + 4, palette().text, panelWidth - 14);
            long estimated = cashout != null ? cashout.payout()
                    : running ? GamblingRules.multiply(state.wager(), at, 100) : initialPayout();
            drawPayout(g, right + 7, panelWidth - 14, estimated, cashout, mx, my);
            drawAutoPanel(g, left, right - left - 6);
        } else if (section == MINES) {
            int right = crashControlsX(), panelWidth = left + room - right, cardTop = top + 14;
            int boardWidth = right - left - 6, boardHeight = autoY() - cardTop - 5;
            GamblingShapes.glow(g, left, cardTop, boardWidth, boardHeight, GamblingShapes.PANEL,
                    resultGlow.color(), resultGlow.amount(MINES, now, anim));
            insetPanel(g, left, cardTop, boardWidth, boardHeight, palette().board());
            insetPanel(g, right, cardTop, panelWidth, bottom - cardTop, palette().background);
            draw(g, t("stake").getString(), right + 7, cardTop + 4, palette().text, panelWidth - 14);
            MineBoard board = mineBoard();
            drawPayout(g, right + 7, panelWidth - 14, board.active() ? board.payout() : initialPayout(), null, mx, my);
            drawMineAutoPanel(g, left, boardWidth);
        } else if (section == CASES) {
            int right = crashControlsX(), controlsWidth = left + room - right, cardTop = top + 14;
            insetPanel(g, right, cardTop, controlsWidth, bottom - cardTop, palette().background);
            draw(g, t("stake").getString(), right + 7, cardTop + 4, palette().text, controlsWidth - 14);
            draw(g, t("cases.difficulty").getString(), right + 7, casesDifficultyY() - 11, palette().secondaryText(), controlsWidth - 14);
            String speedTitle = t("cases.settings.speed").getString();
            int span = controlsWidth - 14;
            int speedY = casesSpeedY() - (casesSpeedTwoRows(span) ? 29 : 10);
            int titleWidth = font.width(speedTitle);
            centered(g, speedTitle, right + 7 + Math.min(span, titleWidth) / 2, speedY,
                    1, span, palette().secondaryText());
            if (casesView.draw(g, font, left, cardTop, right - left - 6, bottom - cardTop, caseDifficulty,
                    visible == null ? null : lastResult(visible, CASES), now)) {
                playCaseSpinSound(now);
            }
        } else if (section == ROULETTE) {
            drawRoulette(g, left, top + 24, room, now);
            if (state != null) {
                long bet = number(wager);
                int pockets = GamblingRules.rouletteWinningPockets(choice);
                String odds = percent(pockets / 37.0);
                double coefficient = state.limits().rtp() * 37.0 / (GamblingRules.SCALE * pockets);
                draw(g, odds + "   •   " + String.format(Locale.ROOT, "%.2f×", coefficient) + "   •   "
                        + format(GamblingRules.roulettePayout(bet, state.limits().rtp(), choice)) + " EMC",
                        left, top + 61, palette().secondaryText(), room);
            }
            drawRouletteResult(g, left, top + 72, room, now);
        } else if (section == UPGRADER) {
            int right = crashControlsX(), controlsWidth = left + room - right;
            insetPanel(g, right, top + 14, controlsWidth, bottom - top - 14, palette().background);
            draw(g, t("stake").getString(), right + 7, y + 60, palette().text, controlsWidth - 14);
            draw(g, t("target").getString(), right + 7, y + 107, palette().text, controlsWidth - 14);
            drawUpgradeLimit(g, right + 7, controlsWidth - 14, mx, my);
            drawUpgrader(g, left, top + 14, right - left - 6, bottom, now, anim);
        } else if (section == HISTORY) {
            int rows = historyRows();
            drawHistory(g, left, top + 39, room - 13, rows, scroll, mx, my);
            var results = filteredHistory();
            if (!results.isEmpty()) {
                draw(g, t("history.range", scroll + 1, Math.min(results.size(), scroll + rows),
                        results.size()).getString(), left, y + h - 21, palette().secondaryText(), room);
            }
        } else if (section == STATS && visible != null) {
            if (statsFilter == CASES) drawCasesStatistics(g, left, top + 59, room, mx, my);
            else drawStatistics(g, left, top + 39, room, mx, my);
        }

        if (section < CRASH || section > CASES) return;
        int footer = y + 24;
        if (state == null) {
            draw(g, t("connecting").getString(), left, footer + 1, palette().secondaryText(), room);
        } else if (section == ROULETTE && spinning(now)) {
            draw(g, t("roulette.spinning").getString(), left, footer + 1, palette().accent, room);
        } else if (section == UPGRADER && upgradeSpinning(now)) {
            draw(g, t("upgrade.rolling").getString(), left, footer + 1, palette().accent, room);
        } else if (!message.isEmpty() && !List.of("result", "running").contains(message)) {
            int ink = switch (message) {
                case "mine_pick", "stale", "auto" -> palette().warning();
                default -> palette().loss();
            };
            draw(g, t("status." + message).getString(), left, footer + 1, ink, room);
        }
    }

    private void drawHistory(GuiGraphics g, int left, int y, int room, int rows, int offset, int mx, int my) {
        List<Result> list = filteredHistory();
        if (list.isEmpty()) draw(g, t(historyFilter == 0 ? "empty" : "history.empty.game").getString(), left, y, palette().secondaryText(), room);
        for (int i = offset; i < Math.min(list.size(), offset + rows); i++) {
            Result r = list.get(i);
            String detail = switch (r.game()) {
                case CRASH -> r.detail() < 0 ? "—" : multiple(r.detail());
                case ROULETTE -> "#" + r.detail();
                case MINES -> RoundHistoryBar.minesLabel(r) + "  ·  " + t("mines.safe", r.detail()).getString();
                case CASES -> {
                    var drop = CasesRules.Outcome.decode(r.detail());
                    yield CasesView.multiplier(drop.multiplier()) + " · " + CasesView.itemName(drop.item()).getString()
                            + " · " + t(drop.difficulty().key()).getString();
                }
                default -> t(r.payout() > 0 ? "success" : "loss").getString();
            };
            long delta = r.payout() - r.wager();
            int row = y + HISTORY_ROW * (i - offset);
            insetPanel(g, left, row, room, HISTORY_ROW - 3, i % 2 == 0 ? palette().background : palette().card);
            String change = signed(BigInteger.valueOf(delta)) + " EMC";
            int changeWidth = Math.min(room / 2, font.width(change));
            draw(g, t(SECTIONS[r.game()]).getString() + " " + detail + "  •  " + format(r.wager()),
                    left + 5, row + 6, palette().text, room - changeWidth - 16);
            int ink = delta < 0 ? palette().loss() : palette().flat()
                    ? delta == 0 ? palette().secondaryText() : palette().winText() : palette().accentText();
            draw(g, change, left + room - changeWidth - 5, row + 6, ink, changeWidth);
            if ((r.game() == CASES || r.game() == CRASH) && mx >= left && mx < left + room
                    && my >= row && my < row + HISTORY_ROW - 3) {
                showRoundTooltip(r);
            }
        }
    }

    private void showRoundTooltip(Result result) {
        if (result.game() == CASES) {
            casesTooltip = CasesTooltip.history(result);
        } else {
            int wrap = Math.min(260, width - 16);
            setTooltipForNextRenderPass(RoundHistoryBar.tooltip(result).stream()
                    .flatMap(line -> font.split(line, wrap).stream()).toList(), DefaultTooltipPositioner.INSTANCE, false);
        }
    }

    private void drawHome(GuiGraphics g, int left, int top, int room) {
        centered(g, "Project Gambling", left + room / 2, top - 2, 1.35f, room, palette().text);
        draw(g, t("home.subtitle").getString(), left, top + 17, palette().secondaryText(), room);
        int stride = Math.min(42, (h - 127) / CASES);
        int info = y + 76 + stride * CASES;
        insetPanel(g, left, info, room, 45, palette().background);
        draw(g, t("emc.shortcuts").getString(), left + 6, info + 4, palette().text, room - 12);
        String[] shortcuts = {"k", "m", "b", "t"};
        int column = (room - 12) / 2;
        for (int i = 0; i < shortcuts.length; i++) {
            draw(g, t("home.shortcut." + shortcuts[i]).getString(),
                    left + 6 + (i % 2) * column, info + 14 + i / 2 * 10, palette().secondaryText(), column - 2);
        }
        draw(g, t("home.example").getString(), left + 6, info + 34, palette().accent, room - 12);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double amount) {
        if (caseDrops) return true;
        if (section == SETTINGS && mx >= body && mx < body + bodyWidth && my >= settingsTop() && my < settingsBottom()) {
            settingsScroll = Math.max(0, Math.min(settingsMaxScroll(), settingsScroll - (int) Math.signum(amount) * 24));
            rebuild();
            return true;
        }
        if (section == HISTORY && state != null && mx >= body && mx < body + bodyWidth
                && my >= y + 34 && my < y + h - 8) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int)Math.signum(amount)));
            if (historySlider != null) historySlider.sync();
            return true;
        }
        if (section == STATS && statsFilter == CASES && mx >= body && mx < body + bodyWidth
                && my >= y + 103 && my < bottom) {
            casesStatsScroll = Math.max(0, Math.min(casesStatsMaxScroll, casesStatsScroll - (int) Math.signum(amount) * 24));
            return true;
        }
        return super.mouseScrolled(mx, my, horizontal, amount);
    }

    private int historyRows() {
        return Math.max(1, (h - 108) / HISTORY_ROW);
    }

    private void drawRoulette(GuiGraphics g, int x, int y, int width, long now) {
        int cell = Math.min(45, (width - 8) / 9);
        float center = x + width / 2f;
        int reelLeft = (int) Math.floor(center - 9 * cell / 2f);
        int reelRight = (int) Math.ceil(center + 9 * cell / 2f);
        boolean moving = spinning(now);
        double position = moving ? rouletteStart + rouletteTravel * ease((now - rouletteSpinAt) / (double) rouletteDuration)
                : Math.max(0, rouletteOutcome);
        int index = (int) Math.floor(position);
        insetPanel(g, x, y - 3, width, 33, palette().background);
        Result settled = visible == null ? null : lastResult(visible, ROULETTE);
        boolean hasResult = !moving && settled != null && settled.detail() == rouletteOutcome;
        float glow = resultGlow.amount(ROULETTE, now, true);
        if (hasResult) GamblingShapes.glow(g, center - cell / 2f + 2, y + 1, cell - 4, 24,
                GamblingShapes.BUTTON, resultGlow.color(), glow);
        g.enableScissor(reelLeft, y, reelRight, y + 26);
        try {
            for (int step = -5; step <= 5; step++) {
                int pocket = index + step;
                int number = Math.floorMod(pocket, ROULETTE_POCKETS);
                float left = (float) (center + (pocket - position) * cell - cell / 2.0);
                int tile = hasResult && step == 0
                        ? settled.outcome() > 0 ? palette().winSurface() : settled.outcome() < 0 ? palette().lossSurface() : palette().card
                        : number % 2 == 0 ? palette().card : palette().panel;
                g.pose().pushPose();
                g.pose().translate(left, 0, 0);
                int ink = palette().text;
                if (palette().flat()) {
                    int edge = !moving && step == 0 ? palette().accent : palette().border;
                    if (hasResult && step == 0) {
                        if (settled.outcome() > 0) ink = palette().winText();
                        if (settled.outcome() < 0) ink = palette().loss();
                        edge = ink;
                    }
                    GamblingShapes.outline(g, 2, y + 1, cell - 4, 24, GamblingShapes.BUTTON, edge, tile);
                } else {
                    panel(g, 2, y + 1, cell - 4, 24, tile);
                }
                if (hasResult && step == 0 && glow > 0) {
                    g.pose().translate(cell / 2f, y + 13, 0);
                    g.pose().scale(1 + 0.22f * glow, 1 + 0.22f * glow, 1);
                    g.pose().translate(-cell / 2f, -y - 13, 0);
                }
                GamblingTheme.drawCentered(g, font, !moving && rouletteOutcome < 0 && step == 0
                        ? "?" : Integer.toString(number), cell / 2, y + 9, ink);
                g.pose().popPose();
            }
        } finally {
            g.disableScissor();
        }
        GamblingPlots.roulettePointers(g, center, y + 1, y + 25);
    }

    private int crashColor(long now, int target, boolean animated) {
        float progress = animated ? (float) ease((now - crashColorAt) / 260.0) : 1;
        int current = mix(crashColorFrom, crashColorTo, progress);
        if (target == crashColorTo) return current;
        crashColorFrom = current;
        crashColorTo = target;
        crashColorAt = now;
        return animated ? current : target;
    }

    private void crashChart(GuiGraphics g, int x, int y, int w, int h, int at, int color, Result cashout,
                            long now, boolean animated) {
        insetPanel(g, x, y, w, h, palette().background);
        boolean active = running();
        boolean continued = cashout != null && cashout.finalCrash() >= cashout.detail();
        boolean reset = !animated || crashFrame == 0 || active && !crashWasRunning;
        double frameBlend = reset ? 1 : -Math.expm1(-Math.max(0, now - crashFrame) / 55.0);
        if (continued) {
            crashVisual = crashPlayback == null ? cashout.finalCrash() : crashPlayback.multiplier(now);
        } else if (reset) {
            crashVisual = at;
        } else {
            crashVisual += (at - crashVisual) * frameBlend;
        }
        crashWasRunning = active;
        crashFrame = now;

        double multiplier = Math.max(1, crashVisual / 100);
        int maxMultiplier = GamblingRules.CRASH_MAX_MULTIPLIER / GamblingRules.HUNDREDTHS;
        double requiredStep = ((continued ? multiplier : Math.max(multiplier, at / 100.0)) - 1) / 3;
        int step = maxMultiplier / 4;
        for (int candidate : CRASH_GRID_STEPS) {
            if (candidate < requiredStep) continue;
            step = candidate;
            break;
        }
        int targetCeiling = step == 1 ? 5 : step * 4;
        crashCeiling += (targetCeiling - crashCeiling) * frameBlend;
        double ceiling = Math.min(maxMultiplier, Math.max(multiplier + .01, crashCeiling));
        int x0 = x + Math.max(30, font.width("x" + maxMultiplier) + 10), x1 = x + w - 8, y0 = y + h - 8;
        if (x1 <= x0 || h <= 16) return;
        int plotHeight = h - 16;
        for (int i = 0; i <= 4; i++) {
            int value = step == 1 ? 1 + i : i == 0 ? 1 : i * step;
            double height = (value - 1) / (ceiling - 1);
            if (height > 1.01) continue;
            int lineY = y0 - (int) Math.round(plotHeight * Math.min(1, height));
            g.hLine(x0, x1, lineY, palette().chartGrid());
            GamblingTheme.drawText(g, font, "x" + value, x + 5, lineY - 4, palette().secondaryText());
        }
        double end = Math.log(multiplier) / Math.log(ceiling);
        float glow = continued ? 0 : resultGlow.amount(CRASH, now, animated);
        int postColor = mix(palette().secondaryText(), palette().accentText(), .25f);
        double split = continued ? Math.log(cashout.detail() / 100.0) / Math.log(ceiling) : -1;
        g.enableScissor(x0 - 6, y + 2, x + w - 2, y + h - 2);
        try {
            GamblingPlots.curve(g, x0, y0, x1 - x0, plotHeight, ceiling, end, continued ? palette().accentText() : color,
                    resultGlow.color(), glow, split, postColor);
        } finally {
            g.disableScissor();
        }

        int center = x + w / 2;
        String label = multiple(continued ? (int) Math.floor(crashVisual + 1e-8) : at);
        float labelScale = Math.min(2.4f, (float) (w - 18) / font.width(label));
        double labelEdge = center + font.width(label) * labelScale / 2 + 7;
        double edgeFraction = Math.min(end, Math.max(0, (labelEdge - x0) / Math.max(1, x1 - x0)));
        int labelY = (int) Math.min(y + h / 2 - 10, GamblingPlots.curveY(y0, plotHeight, ceiling, edgeFraction)
                - labelScale * font.lineHeight - 6);
        if (continued) color = postColor;
        glowingText(g, label, center, Math.max(y + 3, labelY), labelScale, w - 18, color,
                glow > 0 ? resultGlow.color() : color, 0.45f + glow * 0.75f);
    }

    private void drawUpgrader(GuiGraphics g, int left, int top, int width, int controls, long now, boolean anim) {
        long stake = number(wager), targetPayout = number(target);
        double chance = state != null && stake > 0 && targetPayout > stake
                ? GamblingRules.upgradeChance(stake, targetPayout, state.limits().rtp()) : 0;
        long elapsed = now - upgradeSpinAt;
        boolean showingRoll = upgradeSpinAt != 0 && elapsed < (upgradeDuration + UPGRADE_RESULT_HOLD);
        boolean spinning = showingRoll && anim && elapsed < upgradeDuration;
        boolean result = showingRoll && !spinning && roundReveal.pending() == null;
        double shownChance = showingRoll ? upgradeChanceAtBet : chance;
        if (!anim || dialFrame == 0) dialChance = shownChance;
        else dialChance += (shownChance - dialChance) * -Math.expm1(-(now - dialFrame) / 85.0);
        if (Math.abs(dialChance - shownChance) < 0.000001) dialChance = shownChance;
        dialFrame = now;

        int grade = GamblingRules.upgradeGrade(shownChance);
        int color = palette().risk(grade);
        int resultColor = upgradeWon ? palette().win() : palette().loss();
        double spinProgress = anim ? Math.min(1, elapsed / (double) upgradeDuration) : 1;
        int radius = 62;
        float wheelScale = Math.min(1.5f, Math.min(width - 8, controls - top - 8) / 150f);
        float cx = left + width / 2f, cy = top + (controls - top) / 2f;
        if (wheelScale > 0) {
            if (showingRoll) {
                double eased = spinProgress * spinProgress * (3 - 2 * spinProgress);
                dialPointer = spinFrom + (spinTo - spinFrom) * eased;
            } else {
                dialPointer = 0.5 + dialChance / 2;
            }
            double resultAge = anim ? Math.max(0, elapsed - upgradeDuration) : 400;
            float tint = result ? (float) ease(resultAge / 360.0) : 0;
            float flash = result ? resultGlow.amount(UPGRADER, now, anim) : 0;
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().scale(wheelScale, wheelScale, 1);
            try {
                GamblingPlots.dial(g, 0, 0, radius, dialChance, dialPointer, resultColor, flash);

                float scale = 1.95f * (1 + flash * 0.19f);
                int ink = mix(palette().text, resultColor, tint);
                int glow = result ? mix(color, resultColor, tint) : color;
                glowingText(g, percent(showingRoll ? shownChance : dialChance), 0, -11, scale, radius * 2 - 24,
                        ink, glow, 0.42f + flash * 0.52f);
                String status = spinning ? "upgrade.rolling" : result ? (upgradeWon ? "success" : "loss")
                        : "upgrade.grade." + UPGRADE_GRADES[grade];
                if (result) glowingText(g, t(status).getString(), 0, 8, 1, radius * 2 - 21, ink, resultColor, .20f + flash * .23f);
                else centered(g, t(status).getString(), 0, 8, 1f, radius * 2 - 21, color);
            } finally {
                g.pose().popPose();
            }
        }
    }

    private void glowingText(GuiGraphics g, String label, int x, int y, float size, int width,
                             int ink, int glow, float strength) {
        int measured = Math.max(1, font.width(label));
        float scale = Math.min(size, (float) width / measured);
        g.pose().pushPose();
        try {
            g.pose().translate(x, y, 0);
            int glowColor = GamblingMesh.alpha(glow, (int) (strength * 28));
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                g.pose().pushPose();
                g.pose().translate(1.05 * Math.cos(angle), 1.05 * Math.sin(angle), 0);
                g.pose().scale(scale, scale, 1);
                g.drawString(font, label, -measured / 2, 0, glowColor, false);
                g.pose().popPose();
            }
            g.pose().scale(scale, scale, 1);
            g.drawString(font, label, -measured / 2, 0, ink, false);
        } finally {
            g.pose().popPose();
        }
    }

    private void drawCasesStatistics(GuiGraphics g, int x, int top, int room, int mx, int my) {
        CasesStatistics stats = visible.casesStats();
        int foot = stats.partial() ? 14 : 0;
        int limit = bottom - foot;
        int columns = room >= 300 ? 3 : 2;
        int content = switch (casesStatsTab) {
            case 1 -> CasesRules.ITEM_COUNT * 22;
            case 2 -> 3 * 52;
            default -> ((9 + columns - 1) / columns) * 44 + 30;
        };
        casesStatsMaxScroll = Math.max(0, content - (limit - top));
        casesStatsScroll = Math.min(casesStatsScroll, casesStatsMaxScroll);
        int contentY = top - casesStatsScroll;
        int usable = room - (casesStatsMaxScroll > 0 ? 8 : 0);
        g.enableScissor(x, top, x + usable, limit);
        try {
            if (casesStatsTab == 1) drawCasesRarities(g, x, contentY, usable, stats);
            else if (casesStatsTab == 2) drawCasesDifficulties(g, x, contentY, usable, stats, mx, my >= top && my < limit ? my : -1);
            else drawStatistics(g, x, contentY, usable, mx, my >= top && my < limit ? my : -1);
        } finally {
            g.disableScissor();
        }
        if (casesStatsMaxScroll > 0) {
            int track = limit - top;
            int thumb = Math.max(8, track * track / content);
            GamblingShapes.rect(g, x + room - 5, top, 4, track, 2, palette().inset());
            GamblingShapes.rect(g, x + room - 5, top + (track - thumb) * casesStatsScroll / casesStatsMaxScroll,
                    4, thumb, 2, palette().border);
        }
        if (stats.partial()) draw(g, t("cases.stats.partial").getString(), x, limit + 3, palette().secondaryText(), room);
    }

    private void drawCasesRarities(GuiGraphics g, int x, int y, int width, CasesStatistics stats) {
        long total = Math.max(stats.rounds(), visible.gameTotals().get(CASES).rounds());
        int labelWidth = Math.min(92, width / 3), barWidth = width - labelWidth - 57;
        for (int item = 0; item < stats.drops().size(); item++) {
            int row = y + item * 22;
            long count = stats.drops().get(item);
            insetPanel(g, x, row, width, 20, palette().background);
            CasesView.item(g, item, x + 3, row + 2);
            draw(g, CasesView.rarity(item).getString(), x + 23, row + 6, CasesView.rarityText(item), labelWidth - 3);
            int barX = x + labelWidth + 23;
            if (barWidth > 0) {
                GamblingShapes.rect(g, barX, row + 7, barWidth, 6, 3, palette().card);
                float fill = total == 0 ? 0 : (float) Math.min(barWidth, count * (double) barWidth / total);
                if (fill > 0) GamblingShapes.rect(g, barX, row + 7, fill, 6, 3, CasesView.border(item));
            }
            String value = format(count);
            draw(g, value, x + width - 5 - Math.min(30, font.width(value)), row + 6, palette().text, 30);
        }
    }

    private void drawCasesDifficulties(GuiGraphics g, int x, int y, int width, CasesStatistics stats, int mx, int my) {
        for (var difficulty : CasesRules.Difficulty.ALL) {
            var totals = stats.difficulties().get(difficulty.ordinal());
            BigInteger net = totals.paid().subtract(totals.wagered());
            int ink = net.signum() > 0 ? palette().winText() : net.signum() < 0 ? palette().loss() : palette().secondaryText();
            int top = y + difficulty.ordinal() * 52, left = x + 6, column = (width - 16) / 2;
            insetPanel(g, x, top, width, 48, palette().background);
            draw(g, t(difficulty.key()).getString(), left, top + 5, palette().accent, width - 12);
            String best = totals.rounds() == 0 ? "—" : CasesView.multiplier(totals.best());
            draw(g, t("cases.stats.opened").getString() + " · " + format(totals.rounds()), left, top + 17, palette().text, column);
            draw(g, t("round.multiplier", best).getString(), left + column + 4, top + 17, palette().text, column);
            draw(g, t("round.wager", shortEmc(totals.wagered())).getString(), left, top + 28, palette().secondaryText(), column);
            draw(g, t("round.paid", shortEmc(totals.paid())).getString(), left + column + 4, top + 28, palette().secondaryText(), column);
            draw(g, t("net", (net.signum() > 0 ? "+" : "") + shortEmc(net)).getString(), left, top + 39, ink, width - 12);
            if (mx >= x && mx < x + width && my >= top && my < top + 48) {
                var lines = List.of(t("round.wager", format(totals.wagered())), t("round.paid", format(totals.paid())),
                        t("net", signed(net)));
                setTooltipForNextRenderPass(lines.stream().flatMap(line -> font.split(line, Math.min(260, this.width - 16)).stream())
                        .toList(), DefaultTooltipPositioner.INSTANCE, false);
            }
        }
    }

    private String shortEmc(BigInteger amount) {
        return EmcFormatter.format(amount, EmcFormatter.Mode.STATISTICS, decimalComma());
    }

    private void drawStatistics(GuiGraphics g, int x, int y, int width, int mx, int my) {
        Totals stats = visible.gameTotals().get(statsFilter);
        BigInteger turnover = new BigInteger(stats.turnover()), paid = new BigInteger(stats.paid()), net = new BigInteger(stats.net());
        double wins = stats.rounds() == 0 ? 0 : (double) stats.wins() / stats.rounds();
        double losses = stats.rounds() == 0 ? 0 : (double) stats.losses() / stats.rounds();
        var caseStats = visible.casesStats();
        boolean cases = statsFilter == CASES;
        String[] labels = {"stats.label.turnover", "stats.label.paid", "stats.label.net",
                "stats.label.rounds", "stats.label.wins", "stats.label.rate",
                "cases.stats.opened", "cases.stats.best", "cases.stats.biggest"};
        String[] icons = {"↔", "↓", "±", "#", "+", "%", "#", "×", "↓"};
        String[] values = {format(turnover) + " EMC", format(paid) + " EMC", signed(net) + " EMC",
                format(stats.rounds()), format(stats.wins()), percent(wins), format(Math.max(stats.rounds(), caseStats.rounds())),
                caseStats.rounds() == 0 ? "—" : CasesView.multiplier(caseStats.best()), format(caseStats.biggestPayout()) + " EMC"};
        int[] colors = {palette().accent, palette().accent, net.signum() > 0 ? palette().winText()
                : net.signum() < 0 ? palette().loss() : palette().text, palette().text, palette().winText(), palette().winText(),
                palette().text, palette().accent, palette().accent};
        int columns = width >= (cases ? 292 : 320) ? 3 : 2;
        int gap = 6;
        int cardWidth = (width - (columns - 1) * gap) / columns;
        int cards = cases ? 9 : 6;
        int rows = (cards + columns - 1) / columns;
        int cardHeight = cases ? 38 : Math.min(54, (h - 133 - (stats.partial() ? 13 : 0)) / rows);
        for (int i = 0; i < cards; i++) {
            int left = x + i % columns * (cardWidth + gap);
            int top = y + i / columns * (cardHeight + gap);
            insetPanel(g, left, top, cardWidth, cardHeight, palette().background);
            boolean roomy = cardHeight >= 40;
            int labelY = top + (roomy ? 5 : 3);
            GamblingTheme.drawText(g, font, icons[i], left + 6, labelY, colors[i]);
            String name = t(labels[i]).getString();
            if (cases) {
                float labelScale = Math.min(1, (cardWidth - 22f) / Math.max(1, font.width(name)));
                g.pose().pushPose();
                try {
                    g.pose().translate(left + 17, labelY, 0);
                    g.pose().scale(labelScale, labelScale, 1);
                    drawText(g, font, name, 0, 0, palette().secondaryText());
                } finally {
                    g.pose().popPose();
                }
            } else draw(g, name, left + 17, labelY, palette().secondaryText(), cardWidth - 22);
            int offset = roomy ? 19 : 12;
            float scale = roomy ? 1.5f : 1.05f;
            String value = values[i];
            if (i < 3 || i == 8) {
                BigInteger amount = i == 0 ? turnover : i == 1 ? paid : i == 2 ? net : BigInteger.valueOf(caseStats.biggestPayout());
                value = EmcFormatter.format(amount, EmcFormatter.Mode.STATISTICS, decimalComma());
                if (i == 2 && amount.signum() > 0) value = "+" + value;
                centered(g, "EMC", left + cardWidth / 2, top + (roomy ? 34 : 22),
                        roomy ? .60f : .53f, cardWidth - 12, palette().secondaryText());
            }
            centered(g, value, left + cardWidth / 2, top + offset, scale, cardWidth - 12, colors[i]);
            if (mx >= left && mx < left + cardWidth && my >= top && my < top + cardHeight) {
                setTooltipForNextRenderPass(font.split(Component.literal(name + " · " + values[i]), Math.min(260, this.width - 16)),
                        DefaultTooltipPositioner.INSTANCE, false);
            }
        }

        int barY = y + rows * (cardHeight + gap) + 1;
        GamblingShapes.rect(g, x, barY, width, 8, 4, palette().card);
        int winWidth = (int) Math.round(wins * width), loseWidth = (int) Math.round(losses * width);
        statsSegment(g, x, barY, width, x, x + winWidth, palette().winBar());
        statsSegment(g, x, barY, width, x + winWidth, Math.min(x + width, x + winWidth + loseWidth), palette().lossBar());
        draw(g, t("wins", format(stats.wins())).getString(), x, barY + 13, palette().winText(), width / 2);
        String lossesText = t("stats.losses", (stats.partial() && statsFilter == 0 ? "≥" : "") + format(stats.losses())).getString();
        draw(g, lossesText, x + width / 2, barY + 13, palette().loss(), width - width / 2);
        if (stats.partial() && !cases) draw(g, t(statsFilter == 0 ? "stats.partial.all" : "stats.partial.game").getString(),
                x, barY + 25, palette().secondaryText(), width);
    }

    private static void statsSegment(GuiGraphics g, int x, int y, int width, int from, int to, int color) {
        if (to <= from) return;
        g.enableScissor(from, y - 1, to, y + 9);
        try {
            GamblingShapes.rect(g, x, y, width, 8, 4, color);
        } finally {
            g.disableScissor();
        }
    }

    private boolean decimalComma() {
        return DecimalFormatSymbols.getInstance(GamblingClient.locale()).getDecimalSeparator() == ',';
    }

    private void exactTooltip(BigInteger value, boolean signed) {
        String exact = (signed && value.signum() > 0 ? "+" : "") + EmcFormatter.exact(value);
        setTooltipForNextRenderPass(font.split(Component.literal(exact + " EMC"), Math.max(80, width - 24)),
                DefaultTooltipPositioner.INSTANCE, false);
    }

    private long initialPayout() {
        long amount = Math.min(GamblingRules.MAX_AMOUNT, number(wager));
        int factor = autoField != null && autoEnabled().get() ? GamblingRules.parseCrashAutoTarget(autoField.getValue()) : -1;
        return factor > 0 ? GamblingRules.multiply(amount, factor, 100) : amount;
    }

    private void drawPayout(GuiGraphics g, int x, int width, long emc, Result cashout, int mx, int my) {
        int center = x + width / 2;
        int titleHeight = font.lineHeight;
        var title = font.split(t(cashout == null ? "potential" : "cases.payout_label"), width - 8);
        int digitsScale = width >= 105 ? 2 : 1;
        int cardHeight = 8 + title.size() * titleHeight + font.lineHeight * (digitsScale + 1) + 5;
        int y = actionY() - 4 - cardHeight;
        insetPanel(g, x, y, width, cardHeight, palette().panel);
        int textY = y + 4;
        for (var line : title) {
            GamblingTheme.drawText(g, font, line, center - font.width(line) / 2, textY, palette().secondaryText());
            textY += titleHeight;
        }
        textY += 2;
        BigInteger value = BigInteger.valueOf(emc);
        String amount = EmcFormatter.exact(value);
        if (font.width(amount) > width - 8) amount = EmcFormatter.format(value, EmcFormatter.Mode.STATISTICS, decimalComma());
        if (font.width(amount) * digitsScale > width - 8) digitsScale = 1;
        centered(g, amount, center, textY, digitsScale, Math.max(1, width - 8), palette().win());
        GamblingTheme.drawCentered(g, font, "EMC", center, y + cardHeight - font.lineHeight - 4, palette().secondaryText());
        if (mx >= x && mx < x + width && my >= y && my < y + cardHeight) {
            if (cashout == null) exactTooltip(value, false);
            else showRoundTooltip(cashout);
        }
    }

    private void drawAutoPanel(GuiGraphics g, int x, int width) {
        insetPanel(g, x, autoY(), width, bottom - autoY(), palette().background);
        draw(g, t("auto").getString(), x + 5, autoY() + 2, palette().secondaryText(), width - 10);
        GamblingTheme.drawText(g, font, "×", x + width - 12, autoY() + 17, autoEnabled().get() ? palette().text : palette().secondaryText());
    }

    private void drawMineAutoPanel(GuiGraphics g, int x, int width) {
        insetPanel(g, x, autoY(), width, bottom - autoY(), palette().background);
        String title = t("mines.auto.title").getString();
        int space = mineOpenToggle.getX() - x - 9;
        centered(g, title, x + 5 + space / 2, autoY() + 8, 1, space, palette().secondaryText());
    }

    private void drawUpgradeLimit(GuiGraphics g, int x, int width, int mx, int my) {
        int y = upgradeChanceY() - upgradeCardHeight() - 2;
        int height = upgradeCardHeight();
        insetPanel(g, x, y, width, height, palette().panel);
        String title = t("upgrade.limit.label").getString();
        centered(g, title, x + width / 2, y + 2, .92f, width - 8, palette().secondaryText());
        BigInteger amount = state == null ? BigInteger.ZERO : BigInteger.valueOf(upgradeLimit(number(wager)));
        String text = state == null ? "—" : EmcFormatter.format(amount, EmcFormatter.Mode.STATISTICS, decimalComma()) + " EMC";
        int ink = number(target) > 0 && BigInteger.valueOf(number(target)).compareTo(amount) > 0 ? palette().loss() : palette().accentText();
        centered(g, text, x + width / 2, y + (height > 20 ? 14 : 11), 1, width - 8, ink);
        if (state != null && mx >= x && mx < x + width && my >= y && my < y + height) exactTooltip(amount, false);
    }

    private void drawRouletteResult(GuiGraphics g, int left, int top, int room, long now) {
        int available = rouletteChoicesY() - 4 - top;
        int height = Math.min(105, available);
        if (height < 30) return;
        int width = Math.min(300, Math.max(100, room * 3 / 4));
        int x = left + (room - width) / 2, y = top + (available - height) / 2;
        int center = x + width / 2;
        boolean compact = height < 48;
        GamblingShapes.outline(g, x, y, width, height, GamblingShapes.PANEL, palette().dialogBorder(), palette().background);
        String title = t("roulette.result").getString();
        int titleY = y + (compact ? 3 : 9);
        int half = font.width(title) / 2;
        int ext = Math.min(44, Math.max(0, width / 2 - half - 16));
        if (ext > 0) {
            GamblingShapes.rect(g, center - half - 6 - ext, titleY + 4, ext, 1, .5f, palette().card);
            GamblingShapes.rect(g, center + half + 6, titleY + 4, ext, 1, .5f, palette().card);
        }
        centered(g, title, center, titleY, 1, width - 12, palette().secondaryText());
        if (rouletteCard == null) return;
        double hide = rouletteHiddenAt == 0 ? 1 : 1 - ease((now - rouletteHiddenAt) / 160.0);
        long visibleTime = rouletteShownAt == 0 ? 1000 : now - rouletteShownAt;
        if (hide <= 0) return;

        int ink = rouletteCard.outcome() > 0 ? palette().win() : rouletteCard.outcome() < 0 ? palette().loss() : palette().secondaryText();
        int numberY = y + (compact ? 12 : 21);
        int lineY = y + height - (compact ? 11 : 22);
        float scale = Math.min(3.6f, Math.max(1f, (lineY - numberY - 2) / (float) font.lineHeight));
        resultText(g, Integer.toString(rouletteCard.detail()), center, numberY, scale, width - 16, ink,
                hide * ease(visibleTime / 200.0));
        double line = width * .24 * hide * ease((visibleTime - 70) / 340.0);
        if (line > .25) GamblingShapes.rect(g, (float) (center - line), lineY, (float) (2 * line), 2, 1, ink);
        String net = signed(BigInteger.valueOf(rouletteCard.payout() - rouletteCard.wager())) + " EMC";
        resultText(g, net, center, lineY + (compact ? 3 : 7), compact ? .88f : 1.33f,
                width - 16, ink, hide * ease((visibleTime - 240) / 200.0));
    }

    private void resultText(GuiGraphics g, String text, int x, int y, float scale, int width, int ink, double opacity) {
        int alpha = (int) (255 * opacity);
        if (alpha >= 5) centered(g, text, x, y, scale, width, GamblingMesh.alpha(ink, alpha));
    }

    private void centered(GuiGraphics g, String text, int x, int y, float maxScale, int maxWidth, int color) {
        int measured = Math.max(1, font.width(text));
        float scale = Math.min(maxScale, (float) maxWidth / measured);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        GamblingTheme.drawText(g, font, text, -measured / 2, 0, color);
        g.pose().popPose();
    }

    private BigInteger animatedBalance(long now) {
        long numerator = (long)(ease((now - balanceAt) / (double) TRANSITION) * 1000);
        return balanceFrom.add(balanceTo.subtract(balanceFrom).multiply(BigInteger.valueOf(numerator))
                .divide(BigInteger.valueOf(1000)));
    }

    private void draw(GuiGraphics g, String text, int x, int y, int color, int max) {
        GamblingTheme.drawText(g, font, truncate(text, max), x, y, color);
    }

    private String truncate(String text, int max) {
        return font.width(text) <= max ? text : font.plainSubstrByWidth(text, Math.max(0, max - 7)) + "…";
    }

    static String format(Object value) { return EmcFormatter.exact(value); }
    static String signed(BigInteger value) { return (value.signum() > 0 ? "+" : "") + format(value); }
    private static String multiple(int at) { return String.format(Locale.ROOT, "%.2f×", at / 100.0); }
    private static String percent(double n) { return String.format(GamblingClient.locale(), "%.2f%%", n * 100); }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (caseDrops) {
            if (button == 0 && casesView.clickedClose(x, y, width, height)) caseDrops = false;
            return true;
        }
        if (section == SETTINGS && x >= body && x < body + bodyWidth && y >= this.y + 34
                && (y < settingsTop() || y >= settingsBottom())) return false;
        return closing == 0 && super.mouseClicked(x, y, button);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (!caseDrops) return super.keyPressed(key, scan, modifiers);
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) caseDrops = false;
        return true;
    }

    @Override public boolean charTyped(char value, int modifiers) {
        return caseDrops || super.charTyped(value, modifiers);
    }

    @Override
    public void onClose() {
        if (caseDrops) {
            caseDrops = false;
            return;
        }
        mineAuto.stop();
        stopResultSound();
        stopCaseSpinSound();
        if (closing == 0) closing = Util.getMillis();
    }

    @Override
    public void removed() {
        mineAuto.stop();
        casesView.leave();
        bigWinParticles.clear();
        stopResultSound();
        stopCaseSpinSound();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
