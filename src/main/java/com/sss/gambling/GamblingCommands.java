package com.sss.gambling;

import com.mojang.brigadier.arguments.LongArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = ProjectEGambling.ID)
public final class GamblingCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("projecte_gambling")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("set")
                        .then(Commands.literal("maxlimit")
                                .then(Commands.argument("amount", LongArgumentType.longArg(1, GamblingRules.MAX_AMOUNT))
                                        .executes(ctx -> setLimit(ctx.getSource(), LongArgumentType.getLong(ctx, "amount"), true))))
                        .then(Commands.literal("minlimit")
                                .then(Commands.argument("amount", LongArgumentType.longArg(1, GamblingRules.MAX_AMOUNT))
                                        .executes(ctx -> setLimit(ctx.getSource(), LongArgumentType.getLong(ctx, "amount"), false))))));
    }

    private static int setLimit(CommandSourceStack source, long amount, boolean maximum) {
        if (maximum ? amount < GamblingConfig.MIN.get() : amount > GamblingConfig.MAX.get()) {
            source.sendFailure(Component.translatable(maximum ? "gambling.command.max_error" : "gambling.command.min_error"));
            return 0;
        }
        (maximum ? GamblingConfig.MAX : GamblingConfig.MIN).set(amount);
        GamblingConfig.SPEC.save();
        source.sendSuccess(() -> Component.translatable(
                maximum ? "gambling.command.max_set" : "gambling.command.min_set", amount), true);
        return 1;
    }
}

