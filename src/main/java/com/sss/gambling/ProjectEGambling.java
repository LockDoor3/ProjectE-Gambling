package com.sss.gambling;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(ProjectEGambling.ID)
public final class ProjectEGambling {
    public static final String ID = "projecte_gambling";

    public ProjectEGambling(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, GamblingConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, GamblingConfig.CLIENT_SPEC);
        bus.addListener(LegacyMigration::load);
        bus.addListener(GamblingNetwork::register);
        GamblingSounds.register(bus);
    }
}
