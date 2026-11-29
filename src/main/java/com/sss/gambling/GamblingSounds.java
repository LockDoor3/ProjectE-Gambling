package com.sss.gambling;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

final class GamblingSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ProjectEGambling.ID);
    static final RegistryObject<SoundEvent> WIN = register("win");
    static final RegistryObject<SoundEvent> LOSE = register("lose");

    static void register(IEventBus bus) { SOUNDS.register(bus); }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ProjectEGambling.ID, name)));
    }
}

