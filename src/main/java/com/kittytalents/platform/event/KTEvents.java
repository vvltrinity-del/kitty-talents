package com.kittytalents.platform.event;

/** The mod's own events, fired from Fabric callbacks and the mixins in com.kittytalents.mixin. */
public final class KTEvents {
    private KTEvents() {}

    public static final EventList<LivingAttackEvent> LIVING_ATTACK = new EventList<>();
    public static final EventList<LivingHurtEvent> LIVING_HURT = new EventList<>();
    public static final EventList<LivingDamageEvent> LIVING_DAMAGE = new EventList<>();
    public static final EventList<LivingFallEvent> LIVING_FALL = new EventList<>();
    public static final EventList<LivingKnockBackEvent> LIVING_KNOCKBACK = new EventList<>();
    public static final EventList<LivingDeathEvent> LIVING_DEATH = new EventList<>();
    public static final EventList<LivingDropsEvent> LIVING_DROPS = new EventList<>();
    public static final EventList<LivingEvent.LivingTickEvent> LIVING_TICK = new EventList<>();
    public static final EventList<EntityJoinLevelEvent> ENTITY_JOIN = new EventList<>();
}
