package com.kittytalents.cinematics;

/**
 * Every cutscene, attack impact frame, and procedural cat animation pulse synced from server to nearby clients
 * in Kitty Talents 6.0.
 */
public enum CinematicEventType {
    // Full & mini cutscenes
    DIRE_AWAKENING(true, false, 64, 0xFFDC2626),
    APOTHECAT_ASCENSION(true, false, 54, 0xFFFF8000),
    NINE_LIVES_CLUTCH(true, false, 40, 0xFFFACC15),
    BOSS_FINISHER(true, false, 46, 0xFFEF4444),
    ULTIMATE_CAST(true, false, 44, 0xFFA855F7),
    CAPTAIN_RALLY(true, false, 38, 0xFFF59E0B),
    LEVEL_MILESTONE(true, false, 34, 0xFF38BDF8),
    NEW_COMPANION(true, false, 36, 0xFFF472B6),

    // Attack impact frames (2-beat anime flash + speedlines + camera punch)
    IMPACT_CLAW(false, true, 5, 0xFFEF4444),
    IMPACT_POUNCE(false, true, 6, 0xFF38BDF8),
    IMPACT_GUN(false, true, 5, 0xFFFACC15),
    IMPACT_ARCANE(false, true, 6, 0xFFA855F7),

    // Procedural entity animation pulses (applied via RenderLivingEvent on TalentedCat)
    ANIM_CLAW_LUNGE(false, false, 10, 0xFFEF4444),
    ANIM_POUNCE_LEAP(false, false, 14, 0xFF38BDF8),
    ANIM_GUN_RECOIL(false, false, 7, 0xFFFACC15),
    ANIM_GUN_RELOAD(false, false, 28, 0xFFF59E0B),
    ANIM_PET_BOUNCE(false, false, 14, 0xFFF472B6),
    ANIM_ASCEND_LEVITATE(false, false, 56, 0xFFFF8000),

    // Synced player-triggered cat emotes (6.0)
    ANIM_EMOTE_SALUTE(false, false, 34, 0xFFFACC15),
    ANIM_EMOTE_FLIP(false, false, 24, 0xFF38BDF8),
    ANIM_EMOTE_ROLL(false, false, 30, 0xFFF472B6),
    ANIM_EMOTE_CROUCH(false, false, 36, 0xFF22D3EE);

    private final boolean cutscene;
    private final boolean impactFrame;
    private final int defaultDurationTicks;
    private final int defaultAccentArgb;

    CinematicEventType(boolean cutscene, boolean impactFrame, int defaultDurationTicks, int defaultAccentArgb) {
        this.cutscene = cutscene;
        this.impactFrame = impactFrame;
        this.defaultDurationTicks = defaultDurationTicks;
        this.defaultAccentArgb = defaultAccentArgb;
    }

    public boolean isCutscene() {
        return cutscene;
    }

    public boolean isImpactFrame() {
        return impactFrame;
    }

    public boolean isEmote() {
        return this == ANIM_EMOTE_SALUTE
                || this == ANIM_EMOTE_FLIP
                || this == ANIM_EMOTE_ROLL
                || this == ANIM_EMOTE_CROUCH;
    }

    public int defaultDurationTicks() {
        return defaultDurationTicks;
    }

    public int defaultAccentArgb() {
        return defaultAccentArgb;
    }

    public static CinematicEventType fromOrdinal(int ordinal) {
        CinematicEventType[] vals = values();
        return (ordinal >= 0 && ordinal < vals.length) ? vals[ordinal] : IMPACT_CLAW;
    }
}
