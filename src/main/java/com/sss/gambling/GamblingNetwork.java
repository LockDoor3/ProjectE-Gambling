package com.sss.gambling;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

final class GamblingNetwork {
    static final int STATUS = 0, CRASH = 1, ROULETTE = 2, UPGRADER = 3, MINES = 4;
    static final int CASH_OUT = 5, MINE_REVEAL = 6, MINE_CASH_OUT = 7;
    static final int HISTORY_LIMIT = 50;
    private static final int EMC_DECIMAL_LENGTH = 32767;
    static final UUID EMPTY = new UUID(0, 0);
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ProjectEGambling.ID, "main"), () -> "11", "11"::equals, "11"::equals);

    record Request(int action, int menu, UUID token, long wager, long target, int choice) {
        void write(FriendlyByteBuf b) {
            b.writeByte(action).writeInt(menu);
            b.writeUUID(token);
            b.writeLong(wager).writeLong(target).writeByte(choice);
        }

        static Request read(FriendlyByteBuf b) {
            return new Request(b.readUnsignedByte(), b.readInt(), b.readUUID(), b.readLong(),
                    b.readLong(), b.readUnsignedByte());
        }
    }

    record Limits(int rtp, long min, long max, int multiplier, int enabled) {
        boolean allows(int game) { return (enabled & (1 << (game - 1))) != 0; }

        void write(FriendlyByteBuf b) {
            b.writeInt(rtp).writeLong(min).writeLong(max);
            b.writeInt(multiplier).writeByte(enabled);
        }

        static Limits read(FriendlyByteBuf b) {
            return new Limits(b.readInt(), b.readLong(), b.readLong(),
                    b.readInt(), b.readUnsignedByte());
        }
    }

    record Result(UUID id, int game, long wager, long payout, int detail, long minesReachedPayout) {
        static final long UNKNOWN_MINES_PAYOUT = -1;

        Result(UUID id, int game, long wager, long payout, int detail) {
            this(id, game, wager, payout, detail, UNKNOWN_MINES_PAYOUT);
        }

        int outcome() {
            if (game == MINES) return payout > 0 ? 1 : -1;
            return Long.compare(payout, wager);
        }

        double minesMultiplier() {
            if (wager <= 0) return Double.NaN;
            if (minesReachedPayout >= 0) return (double) minesReachedPayout / wager;
            if (payout > 0) return (double) payout / wager;
            return detail == 0 ? 1 : Double.NaN;
        }

        void write(FriendlyByteBuf b) {
            b.writeUUID(id);
            b.writeByte(game).writeLong(wager).writeLong(payout).writeInt(detail).writeLong(minesReachedPayout);
        }
        static Result read(FriendlyByteBuf b) {
            return new Result(b.readUUID(), b.readUnsignedByte(), b.readLong(), b.readLong(), b.readInt(), b.readLong());
        }
    }

    record MineBoard(int count, int revealed, int exploded, int visibleMines, long wager, long payout, boolean active) {
        static final MineBoard EMPTY = new MineBoard(0, 0, -1, 0, 0, 0, false);
    }

    record Totals(String turnover, String paid, String net, long rounds, long wins, long losses, boolean partial) {
        void write(FriendlyByteBuf b) {
            b.writeUtf(turnover, EMC_DECIMAL_LENGTH).writeUtf(paid, EMC_DECIMAL_LENGTH).writeUtf(net, EMC_DECIMAL_LENGTH);
            b.writeLong(rounds).writeLong(wins).writeLong(losses).writeBoolean(partial);
        }

        static Totals read(FriendlyByteBuf b) {
            return new Totals(b.readUtf(EMC_DECIMAL_LENGTH), b.readUtf(EMC_DECIMAL_LENGTH), b.readUtf(EMC_DECIMAL_LENGTH),
                    b.readLong(), b.readLong(), b.readLong(), b.readBoolean());
        }
    }

    record State(int menu, UUID token, String balance, Limits limits, int crashTime,
                 int cap, long wager, String status, long played, long wins, String net,
                 String turnover, String paid, boolean partialTotals, List<Result> history, MineBoard mines,
                 List<Totals> gameTotals) {
        void write(FriendlyByteBuf b) {
            b.writeInt(menu);
            b.writeUUID(token).writeUtf(balance, EMC_DECIMAL_LENGTH);
            limits.write(b);
            b.writeInt(crashTime).writeInt(cap).writeLong(wager);
            b.writeUtf(status, 64);
            b.writeLong(played).writeLong(wins);
            b.writeUtf(net, EMC_DECIMAL_LENGTH).writeUtf(turnover, EMC_DECIMAL_LENGTH).writeUtf(paid, EMC_DECIMAL_LENGTH);
            b.writeBoolean(partialTotals);
            b.writeVarInt(history.size());
            history.forEach(result -> result.write(b));
            b.writeByte(mines.count()).writeInt(mines.revealed()).writeByte(mines.exploded()); b.writeInt(mines.visibleMines());
            b.writeLong(mines.wager()).writeLong(mines.payout()).writeBoolean(mines.active());
            gameTotals.forEach(total -> total.write(b));
        }

        static State read(FriendlyByteBuf b) {
            int menu = b.readInt();
            UUID token = b.readUUID();
            String balance = b.readUtf(EMC_DECIMAL_LENGTH);
            Limits limits = Limits.read(b);
            int crash = b.readInt(), cap = b.readInt();
            long wager = b.readLong();
            String status = b.readUtf(64);
            long played = b.readLong(), wins = b.readLong();
            String net = b.readUtf(EMC_DECIMAL_LENGTH);
            String turnover = b.readUtf(EMC_DECIMAL_LENGTH), paid = b.readUtf(EMC_DECIMAL_LENGTH);
            boolean partial = b.readBoolean();
            int count = b.readVarInt();
            if (count < 0 || count > HISTORY_LIMIT) throw new IllegalArgumentException("Invalid history length");
            List<Result> history = new ArrayList<>(count);
            for (int i = 0; i < count; i++) history.add(Result.read(b));
            MineBoard mines = new MineBoard(b.readUnsignedByte(), b.readInt(), b.readByte(), b.readInt(),
                    b.readLong(), b.readLong(), b.readBoolean());
            List<Totals> totals = new ArrayList<>(MINES + 1);
            for (int i = 0; i <= MINES; i++) totals.add(Totals.read(b));
            return new State(menu, token, balance, limits, crash, cap, wager, status, played, wins, net,
                    turnover, paid, partial, history, mines, totals);
        }
    }

    static void register() {
        CHANNEL.messageBuilder(Request.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Request::write).decoder(Request::read)
                .consumerMainThread((request, context) -> GamblingServer.handle(context.get().getSender(), request))
                .add();
        CHANNEL.messageBuilder(State.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(State::write).decoder(State::read)
                .consumerMainThread((state, context) -> GamblingClient.receive(state))
                .add();
    }

    static void request(Request request) { CHANNEL.sendToServer(request); }
    static void reply(ServerPlayer player, State state) { CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), state); }
}











