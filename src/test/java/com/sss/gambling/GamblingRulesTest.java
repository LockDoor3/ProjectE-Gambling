package com.sss.gambling;

import java.util.Random;

public final class GamblingRulesTest {
    private static final int RTP = 9500;
    private static final int ROUNDS = 500_000;
    private static final long WAGER = 100_000;
    private static final long LARGE_LEGACY_MINES_PAYOUT = 5_200_300_000_000_000_000L;

    public static void main(String[] args) {
        GamblingPaletteTest.verify();
        checkReleaseCompatibility();
        checkVisualResults();
        checkAutoAndFormatting();
        checkMineAutoOpen();
        for (int choice = 0; choice < GamblingRules.ROULETTE_CHOICES; choice++) {
            long sum = 0;
            for (int value = 0; value < 37; value++) {
                if (GamblingRules.rouletteWins(value, choice)) {
                    sum += GamblingRules.roulettePayout(WAGER, RTP, choice);
                }
            }
            assertRtp("Roulette " + choice, sum, 37, 0.00001);
        }
        for (int pocket = 1; pocket <= 36; pocket++) {
            for (int choice = 3; choice < GamblingRules.ROULETTE_CHOICES; choice++) {
                check(GamblingRules.rouletteWins(pocket, choice) == (choice == 3 + (pocket - 1) / 12),
                        "Dozen boundaries for pocket " + pocket);
                check(!GamblingRules.rouletteWins(0, choice), "Zero never wins a dozen bet");
            }
        }

        Random rng = new Random(20261128L);
        for (int at : new int[]{100, 150, 200, 350, 500}) {
            long sum = 0;
            for (int round = 0; round < ROUNDS; round++) {
                if (GamblingRules.crashPoint(rng.nextDouble(), RTP, 500) >= at) {
                    sum += GamblingRules.multiply(WAGER, at, 100);
                }
            }
            assertRtp("Crash " + at / 100.0 + "x", sum, ROUNDS, 0.008);
        }

        for (long target : new long[]{150_000, 300_000, 500_000}) {
            long sum = 0;
            for (int round = 0; round < ROUNDS; round++) {
                if (rng.nextDouble() < GamblingRules.upgradeChance(WAGER, target, RTP)) sum += target;
            }
            assertRtp("Upgrader " + target, sum, ROUNDS, 0.008);
        }

        check(GamblingRules.roulettePayout(1, RTP, 0) == 1, "Rounding must be down");
        check(GamblingRules.crashPoint(0, RTP, 500) == 500, "Crash cap");
        check(GamblingRules.crashAt(0) == 100 && GamblingRules.crashAt(7500) == 200
                && GamblingRules.crashAt(15000) == 400 && GamblingRules.crashAt(1_000_000) == 10_000, "Crash clock");
        check(GamblingRules.upgradeGrade(0.0499) == 0 && GamblingRules.upgradeGrade(0.05) == 1
                && GamblingRules.upgradeGrade(0.35) == 2 && GamblingRules.upgradeGrade(0.65) == 2
                && GamblingRules.upgradeGrade(0.6501) == 3 && GamblingRules.upgradeGrade(0.85) == 3
                && GamblingRules.upgradeGrade(0.8501) == 4, "Upgrader chance bands");
        long cap = GamblingRules.upgradePayoutLimit(1000, RTP);
        check(cap == 95_000, "At 95% RTP a 1,000 EMC wager permits a 95,000 EMC payout");
        check(GamblingRules.upgradeChance(1000, cap, RTP) >= 0.01, "Boundary payout permits a 1% chance");
        check(GamblingRules.upgradeChance(1000, cap + 1, RTP) < 0.01, "Next EMC falls below 1%");
        check(GamblingRules.upgradePayoutLimit(101, 9555) == 9650, "Fractional limit rounds down");
        check(GamblingRules.upgradePayoutLimit(1000, 10_000) == 100_000, "100x absolute limit");
        check(GamblingRules.upgradePayoutLimit(1_000_000_000L, RTP) == 95_000_000_000L, "Large wager scales payout");
        check(GamblingRules.parseEmc("1k") == 1000 && GamblingRules.parseEmc("1kk") == 1_000_000
                && GamblingRules.parseEmc("1m") == 1_000_000 && GamblingRules.parseEmc("1.5K") == 1500
                && GamblingRules.parseEmc("2,5b") == 2_500_000_000L && GamblingRules.parseEmc("1t") == 1_000_000_000_000L,
                "EMC abbreviations");
        check(GamblingRules.parseEmc("1.001") == 0 && GamblingRules.parseEmc("5km") == 0
                && GamblingRules.parseEmc("9999999999999t") == 0, "Invalid or oversized input");
        check(GamblingRules.multiply(GamblingRules.MAX_AMOUNT, 10_000, 100) == 100_000_000_000_000L,
                "Large wager multiplication");
        check(GamblingRules.minesPayout(1000, 24, 1, RTP) == 23_750, "Single safe tile payout");
        check(GamblingRules.minesPayout(1000, 1, 1, RTP) == 989, "First tile payout rounds down");
        check(GamblingRules.minesPayout(1000, 5, 2, RTP) == 1500, "Two safe tile payout");
        check(GamblingRules.minesPayout(25_600, 13, 4, RTP) == 621_511
                && GamblingRules.minesPayout(25_600, 13, 5, RTP) == 1_547_586
                && GamblingRules.minesPayout(25_600, 13, 6, RTP) == 2_318_692,
                "Payout grows more slowly after 50x");
        for (int mines = 1; mines < 25; mines++) {
            int mask = GamblingRules.minesMask(rng, mines);
            check(Integer.bitCount(mask) == mines && mask >>> 25 == 0, "Mine arrangement");
            double survival = 1;
            long previousPayout = 0;
            for (int picks = 1; picks <= 25 - mines; picks++) {
                survival *= (double) (26 - mines - picks) / (26 - picks);
                long payout = GamblingRules.minesPayout(WAGER, mines, picks, RTP);
                check(payout > previousPayout, "Every safe tile raises the payout");
                previousPayout = payout;
                double observed = payout * survival / WAGER;
                check(observed <= 0.95 + 1e-12, "Minesweeper payout stays within the configured RTP");
                if (0.95 / survival <= GamblingRules.MINES_SLOWDOWN_START) {
                    check(Math.abs(observed - 0.95) <= 0.00001, "Minesweeper RTP before the slowdown");
                }
                long maxStakePayout = GamblingRules.minesPayout(
                        GamblingRules.MAX_AMOUNT, mines, picks, GamblingRules.SCALE);
                check(maxStakePayout < 300 * GamblingRules.MAX_AMOUNT, "Mines payout stays below 300x at 100% RTP");
            }
        }
    }

    private static void checkReleaseCompatibility() {
        var player = new net.minecraft.nbt.CompoundTag();
        var legacy = new net.minecraft.nbt.CompoundTag();
        var pending = new net.minecraft.nbt.CompoundTag();
        var id = java.util.UUID.randomUUID();
        pending.putUUID("id", id);
        pending.putLong("wager", WAGER);
        legacy.put("pending", pending);
        legacy.putLong("played", 8);
        player.put(LegacyMigration.OLD_ID, legacy);
        var migrated = GamblingServer.migratePlayerData(player);
        check(migrated.getLong("played") == 8 && !player.contains(LegacyMigration.OLD_ID), "Legacy player data moves once");
        check(GamblingServer.consumePending(migrated, java.util.UUID.randomUUID(), WAGER) == 0
                && GamblingServer.consumePending(migrated, id, WAGER + 1) == 0, "Wrong round or stake cannot consume pending wager");
        check(GamblingServer.consumePending(migrated, id, WAGER) == WAGER
                && GamblingServer.consumePending(GamblingServer.migratePlayerData(player), id, WAGER) == 0,
                "Pending wager can be settled or recovered only once");
        var other = new net.minecraft.nbt.CompoundTag();
        check(GamblingServer.migratePlayerData(other).getLong("played") == 0, "Player ledgers stay separate");

        String huge = "1" + "0".repeat(4096);
        var limits = new GamblingNetwork.Limits(RTP, 100, GamblingRules.MAX_AMOUNT, 5000, 15);
        var total = new GamblingNetwork.Totals(huge, huge, "0", 12, 6, 6, false);
        var result = new GamblingNetwork.Result(id, GamblingNetwork.MINES, GamblingRules.MAX_AMOUNT,
                LARGE_LEGACY_MINES_PAYOUT, 12);
        var minesLoss = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.MINES, 1000, 0, 4, 15_000);
        check(minesLoss.minesMultiplier() == 15 && minesLoss.outcome() < 0 && minesLoss.payout() == 0,
                "Mines history keeps the reached multiplier and the actual loss");
        check(new GamblingNetwork.Result(id, GamblingNetwork.MINES, 1000, 0, 0).minesMultiplier() == 1
                && Double.isNaN(new GamblingNetwork.Result(id, GamblingNetwork.MINES, 1000, 0, 4).minesMultiplier())
                && result.minesMultiplier() == 5_200_300,
                "Legacy Mines history only displays a multiplier when it can be recovered");
        var board = new GamblingNetwork.MineBoard(13, (1 << 12) - 1, -1, 0,
                GamblingRules.MAX_AMOUNT, LARGE_LEGACY_MINES_PAYOUT, false);
        var state = new GamblingNetwork.State(4, id, huge, limits, -1, 0, 0, "result", 12, 6, "0",
                huge, huge, false, java.util.List.of(result, minesLoss), board,
                java.util.Collections.nCopies(5, total));
        var buffer = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            state.write(buffer);
            check(state.equals(GamblingNetwork.State.read(buffer)) && !buffer.isReadable(),
                    "Exact large balances, Mines payouts and round IDs survive the packet codec");
        } finally {
            buffer.release();
        }
        System.out.println("Verified player-data migration, one-time settlement, ledger isolation and 4097-digit EMC packet");
    }

    private static void checkAutoAndFormatting() {
        for (int target : new int[]{120, 150, 200, 500, 1000}) {
            check(GamblingRules.validAutoTarget(target, 5000), "Auto preset within cap");
            check(!GamblingRules.crashAutoReached(target - 1, target, target), "Auto must wait for multiplier");
            check(GamblingRules.crashAutoReached(target + 3, target, target), "Crash tie honors reached multiplier");
            check(!GamblingRules.crashAutoReached(target + 3, target - 1, target), "Crash before target loses");
        }
        check(!GamblingRules.validAutoTarget(100, 5000) && !GamblingRules.validAutoTarget(5001, 5000)
                && !GamblingRules.validAutoTarget(Long.MAX_VALUE, 5000), "Auto targets validated");
        check(GamblingRules.upgradeTarget(100_000, 50, 9500) == 190_000
                && GamblingRules.upgradeTarget(100_000, 30, 9500) == 316_667
                && GamblingRules.upgradeTarget(100_000, 70, 9500) == 135_714, "Chance presets use server RTP");
        check(GamblingRules.upgradeTarget(1, 70, 9500) == 2, "Chance preset respects minimum gain");

        var stats = EmcFormatter.Mode.STATISTICS;
        var balance = EmcFormatter.Mode.BALANCE;
        check(EmcFormatter.format(java.math.BigInteger.valueOf(999_999_999), stats, false).equals("999,999,999"), "Statistics exact threshold");
        check(EmcFormatter.format(java.math.BigInteger.valueOf(605_000_000_000L), stats, false).equals("605 Billion"), "Statistics uses full unit");
        check(EmcFormatter.format(java.math.BigInteger.valueOf(-999_999_000_000L), stats, false).equals("−1 Trillion"), "Rounded units promote");
        check(EmcFormatter.format(java.math.BigInteger.valueOf(54_664_709_973_374L), balance, false)
                .equals("54,664,709,973,374"), "Balance exact threshold");
        check(EmcFormatter.format(java.math.BigInteger.valueOf(1_320_000_000_000_000L), balance, true)
                .equals("1,32 Quadrillion"), "Russian decimal separator");
        check(EmcFormatter.format(java.math.BigInteger.TEN.pow(63), stats, false).equals("1 Vigintillion")
                && !EmcFormatter.format(java.math.BigInteger.TEN.pow(66), stats, false).matches(".*[a-zA-Z].*"),
                "Beyond named range stays exact");
    }

    private static void checkMineAutoOpen() {
        var auto = new MineAutoOpen();
        var random = new java.util.Random(42);
        int remaining = (1 << 4) | (1 << 12);
        int revealed = ((1 << GamblingRules.MINE_CELLS) - 1) & ~remaining;
        check(auto.next(revealed, 1000, random) < 0, "Switch does not start a sequence");
        auto.start(10, 2, 500, 1000);
        int first = auto.next(revealed, 1000, random);
        check((remaining & (1 << first)) != 0, "Auto-open only chooses closed cells");
        check(auto.next(revealed, 1800, random) < 0, "No requests before server confirmation");
        revealed |= 1 << first;
        auto.confirm(true, revealed, false, 1800);
        check(auto.next(revealed, 2299, random) < 0, "Next tile waits for the prior animation");
        int next = auto.next(revealed, 2300, random);
        check(next >= 0 && next != first, "Next reveal chooses another closed tile");
        auto.confirm(false, revealed, false, 2400);
        check(!auto.active() && auto.next(revealed, 3000, random) < 0, "End of round stops auto-open");
        auto.start(3, 3, 1000, 4000);
        check(auto.next(0, 4000, random) >= 0, "Second sequence starts explicitly");
        auto.stop();
        auto.confirm(true, (1 << GamblingRules.MINE_CELLS) - 1, false, 4100);
        check(!auto.active() && auto.next(0, 6000, random) < 0, "Late confirmation cannot restart a cancelled sequence");
        for (int interval : new int[]{500, 750, 1000}) {
            auto.start(2, 25, interval, 7000);
            int tile = auto.next(0, 7000, random);
            auto.confirm(true, 1 << tile, false, 7000);
            check(auto.next(1 << tile, 7000 + interval - 1, random) < 0, "Selected interval respected");
            check(auto.next(1 << tile, 7000 + interval, random) >= 0, "Next reveal becomes eligible");
            auto.stop();
        }
    }

    private static void checkVisualResults() {
        var seen = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.UPGRADER, 1000, 0, 250_002);
        var next = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.UPGRADER, 1000, 3800, 250_002);
        var later = new GamblingNetwork.Result(java.util.UUID.randomUUID(), GamblingNetwork.ROULETTE, 1000, 0, 7);
        var disclosure = new RoundReveal();
        disclosure.sync(java.util.List.of(seen));
        check(!disclosure.stage(seen, 200), "Existing history does not replay");
        check(disclosure.stage(next, 500), "New server result stages");
        check(!disclosure.stage(next, 450) && disclosure.reveal(499, true) == null, "Result remains hidden until its deadline");
        check(disclosure.reveal(500, true) == next && disclosure.reveal(501, true) == null, "Result reveals exactly once");
        check(!disclosure.stage(next, 600) && !disclosure.stage(seen, 600), "Resent results do not replay");
        check(disclosure.stage(later, 800) && disclosure.reveal(600, false) == later, "Disabled animations reveal immediately");
        check(ResultGlowAnimation.intensity(0) == 0 && ResultGlowAnimation.intensity(50) > 0
                && ResultGlowAnimation.intensity(100) == 1 && ResultGlowAnimation.intensity(200) == 1
                && ResultGlowAnimation.intensity(350) > 0 && ResultGlowAnimation.intensity(500) == 0,
                "Result glow follows the 500 ms envelope");
    }

    private static void assertRtp(String name, long payout, int rounds, double tolerance) {
        double rtp = payout / ((double) WAGER * rounds);
        System.out.printf("%s: %.4f%%%n", name, rtp * 100);
        check(Math.abs(rtp - 0.95) <= tolerance, name + " RTP " + rtp);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}


