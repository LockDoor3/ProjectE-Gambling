package com.sss.gambling;

import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ProjectEGambling.ID)
public final class ProjectEGambling {
    public static final String ID = "projecte_gambling";

    public ProjectEGambling() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, GamblingConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, GamblingConfig.CLIENT_SPEC);
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(LegacyMigration::load);
        GamblingSounds.register(bus);
        GamblingNetwork.register();
    }
}


