package com.kittytalents.loader;

import com.kittytalents.loader.bus.EventBus;
import com.kittytalents.loader.fml.common.EventBusSubscriber;
import com.kittytalents.loader.neoforge.common.NeoForge;

/** Every class marked {@link EventBusSubscriber}; SubscribersTest fails when one is missing here. */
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
        register(com.kittytalents.network.PacketHandler.class);
        register(com.kittytalents.talent.effect.TalentEngine.class);
    }

    /** Only on the GameTest server. */
    public static void registerTests() {
        register(com.kittytalents.test.GameTestWorldSetup.class);
        register(com.kittytalents.test.KittyRegressionGameTests.ApiListener.class);
    }

    public static void register(Class<?> type) {
        EventBusSubscriber s = type.getAnnotation(EventBusSubscriber.class);
        if (s == null) throw new IllegalArgumentException(type + " is not marked @EventBusSubscriber");
        EventBus bus = s.bus() == EventBusSubscriber.Bus.MOD ? NeoForge.MOD_BUS : NeoForge.EVENT_BUS;
        bus.register(type);
    }
}
