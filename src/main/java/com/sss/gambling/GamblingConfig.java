package com.sss.gambling;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

final class GamblingConfig {
    static final ForgeConfigSpec SPEC, CLIENT_SPEC;
    static final ForgeConfigSpec.IntValue RTP, MULTIPLIER, COOLDOWN;
    static final ForgeConfigSpec.LongValue MIN, MAX;
    static final ForgeConfigSpec.BooleanValue CRASH, ROULETTE, UPGRADER, MINES;
    static final ForgeConfigSpec.BooleanValue RESULT_SOUNDS;
    static final ForgeConfigSpec.EnumValue<GamblingPalette> GUI_THEME;
    static final ForgeConfigSpec.IntValue RESULT_VOLUME;
    static final ForgeConfigSpec.IntValue ROULETTE_DURATION, UPGRADE_DURATION;
    static final ForgeConfigSpec.BooleanValue CRASH_AUTO;
    static final ForgeConfigSpec.IntValue CRASH_AUTO_TARGET;
    static final ForgeConfigSpec.BooleanValue SERVER_IMPORTED, CLIENT_IMPORTED;

    static {
        var b = new ForgeConfigSpec.Builder();
        RTP = b.comment("Return to player in basis points. 9500 means 95%.")
                .defineInRange("rtp", 9500, 100, GamblingRules.SCALE);
        MIN = b.defineInRange("minimumWager", 100L, 1, GamblingRules.MAX_AMOUNT);
        MAX = b.defineInRange("maximumWager", 10_000_000L, 1, GamblingRules.MAX_AMOUNT);
        MULTIPLIER = b.comment("Crash and Roulette cap in hundredths. 5000 means 50x.")
                .defineInRange("maximumMultiplier", 5000, 101, 10_000);
        COOLDOWN = b.defineInRange("cooldownMillis", 1000, 100, 60_000);
        CRASH = b.define("crashEnabled", true);
        ROULETTE = b.define("rouletteEnabled", true);
        UPGRADER = b.define("upgraderEnabled", true);
        MINES = b.define("minesweeperEnabled", true);
        SERVER_IMPORTED = b.comment("Whether legacy settings from pre-release builds have been imported.")
                .define("legacyImported", false);
        SPEC = b.build();
        var client = new ForgeConfigSpec.Builder();
        GUI_THEME = client.comment("Color theme used by the Project Gambling interface.")
                .defineEnum("theme", GamblingPalette.BLUE);
        RESULT_SOUNDS = client.define("resultSounds", true);
        RESULT_VOLUME = client.defineInRange("resultVolume", 100, 0, 100);
        ROULETTE_DURATION = client.defineInRange("rouletteTenths", 20, 10, 30);
        UPGRADE_DURATION = client.defineInRange("upgraderTenths", 20, 10, 30);
        CRASH_AUTO = client.define("crashAutoCashout", false);
        CRASH_AUTO_TARGET = client.defineInRange("crashAutoTarget", 200, 101, 10_000);
        CLIENT_IMPORTED = client.comment("Whether legacy settings from pre-release builds have been imported.")
                .define("legacyImported", false);
        CLIENT_SPEC = client.build();
    }

    static List<ForgeConfigSpec.ConfigValue<?>> serverValues() {
        return List.of(RTP, MIN, MAX, MULTIPLIER, COOLDOWN, CRASH, ROULETTE, UPGRADER, MINES);
    }

    static List<ForgeConfigSpec.ConfigValue<?>> clientValues() {
        return List.of(RESULT_SOUNDS, RESULT_VOLUME, ROULETTE_DURATION, UPGRADE_DURATION, CRASH_AUTO, CRASH_AUTO_TARGET);
    }

    static GamblingNetwork.Limits limits() {
        return new GamblingNetwork.Limits(RTP.get(), Math.min(MIN.get(), MAX.get()), MAX.get(),
                MULTIPLIER.get(), (CRASH.get() ? 1 : 0) | (ROULETTE.get() ? 2 : 0)
                        | (UPGRADER.get() ? 4 : 0) | (MINES.get() ? 8 : 0));
    }
}





