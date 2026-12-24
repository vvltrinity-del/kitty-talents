package com.kittytalents.loader;

import com.kittytalents.loader.eventbus.EventBus;
import com.kittytalents.loader.fml.common.Mod;
import com.kittytalents.loader.common.MinecraftForge;

/** Every class marked {@link Mod.EventBusSubscriber}; SubscribersTest fails when one is missing here. */
public final class Subscribers {
    private Subscribers() {}

    public static void registerCommon() {
        register(com.kittytalents.combat.FelineCombatEngine.class);
        register(com.kittytalents.combat.FelineStatusEffects.class);
        register(com.kittytalents.combat.RolePromotions.class);
        register(com.kittytalents.core.CatRecovery.class);
        register(com.kittytalents.core.VanillaRevert.class);
        register(com.kittytalents.event.ForgeEvents.class);
        register(com.kittytalents.event.ModCommonEvents.class);
        register(com.kittytalents.event.NekoNightManager.class);
        register(com.kittytalents.network.PacketConductCat.Pending.class);
        register(com.kittytalents.talent.effect.TalentEngine.class);
    }

    /** Only on the GameTest server. */
    public static void registerTests() {
        register(com.kittytalents.test.GameTestWorldSetup.class);
        register(com.kittytalents.test.KittyRegressionGameTests.ApiListener.class);
    }

    public static void register(Class<?> type) {
        Mod.EventBusSubscriber s = type.getAnnotation(Mod.EventBusSubscriber.class);
        if (s == null) throw new IllegalArgumentException(type + " is not marked @EventBusSubscriber");
        EventBus bus = s.bus() == Mod.EventBusSubscriber.Bus.MOD ? MinecraftForge.MOD_BUS : MinecraftForge.EVENT_BUS;
        bus.register(type);
    }
}
