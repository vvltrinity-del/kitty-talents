package com.kittytalents.config;

import com.kittytalents.loader.common.ForgeConfigSpec;

/**
 * Per-player display & cinematics settings (config/kittytalents-client.toml).
 * All cinematic features (cutscenes, attack impact frames, procedural cat animations) default to OFF
 * and can be toggled live in-game via Pause -> Mods -> Kitty Talents -> Config or `/ktcinematics` with zero restart.
 */
public final class KittyTalentsClientConfig {
    public static final ForgeConfigSpec SPEC;

    // HUD
    public static final ForgeConfigSpec.BooleanValue SHOW_COMPANION_HUD;
    public static final ForgeConfigSpec.IntValue COMPANION_HUD_MAX;
    public static final ForgeConfigSpec.IntValue COMPANION_HUD_RANGE;
    public static final ForgeConfigSpec.BooleanValue SHOW_FRIEND_CATS;
    public static final ForgeConfigSpec.BooleanValue SHOW_TWINE_MARKERS;
    public static final ForgeConfigSpec.EnumValue<PawButton> PAW_BUTTON;
    public static final ForgeConfigSpec.BooleanValue TWINE_ANIMATION;

    // Cinematics (6.0 — all defaulted to OFF, live in-game toggles)
    public static final ForgeConfigSpec.BooleanValue CINEMATICS_MASTER;
    public static final ForgeConfigSpec.BooleanValue CINEMATICS_CUTSCENES;
    public static final ForgeConfigSpec.BooleanValue CINEMATICS_IMPACT_FRAMES;
    public static final ForgeConfigSpec.BooleanValue CINEMATICS_CAT_ANIMATIONS;
    public static final ForgeConfigSpec.BooleanValue CINEMATICS_CAMERA_EFFECTS;
    public static final ForgeConfigSpec.BooleanValue CINEMATICS_LETTERBOX_BARS;
    public static final ForgeConfigSpec.BooleanValue CINEMATICS_SOUND_CUES;
    public static final ForgeConfigSpec.EnumValue<ImpactTriggerMode> IMPACT_TRIGGER_MODE;
    public static final ForgeConfigSpec.EnumValue<ImpactIntensity> IMPACT_INTENSITY;
    public static final ForgeConfigSpec.IntValue IMPACT_COOLDOWN_TICKS;

    /** AUTO: only where there are no keys, in an Android launcher. */
    public enum PawButton {
        AUTO, ON, OFF;

        public PawButton next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    public enum ImpactTriggerMode {
        CRITS_AND_KILLS("Crits & Kills"),
        HEAVY_HITS("Heavy Hits (8+ dmg)"),
        ALL_ATTACKS("Every Cat Strike");

        private final String label;

        ImpactTriggerMode(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        public ImpactTriggerMode next() {
            ImpactTriggerMode[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    public enum ImpactIntensity {
        SUBTLE("Subtle", 0.55F, 0.55F),
        ANIME("Anime", 1.0F, 1.0F),
        OVERDRIVE("Overdrive", 1.35F, 1.35F);

        private final String label;
        private final float visualScale;
        private final float cameraScale;

        ImpactIntensity(String label, float visualScale, float cameraScale) {
            this.label = label;
            this.visualScale = visualScale;
            this.cameraScale = cameraScale;
        }

        public String label() {
            return label;
        }

        public float visualScale() {
            return visualScale;
        }

        public float cameraScale() {
            return cameraScale;
        }

        public ImpactIntensity next() {
            ImpactIntensity[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("hud");
        SHOW_COMPANION_HUD = b.comment("Show small health cards for your cats that are following you (or hurt) nearby.")
                .define("showCompanionHud", true);
        COMPANION_HUD_MAX = b.comment("How many companion cards to show at most.")
                .defineInRange("companionHudMax", 3, 1, 6);
        COMPANION_HUD_RANGE = b.comment("Only cats within this many blocks get a card.")
                .defineInRange("companionHudRange", 32, 8, 128);
        SHOW_FRIEND_CATS = b.comment("Also show cards for cats of players you share a cat with (they co-own one of yours, or you co-own one of theirs).")
                .define("showFriendCats", false);
        SHOW_TWINE_MARKERS = b.comment("Show a small label over cats other players are Twined with, and where their body rests.")
                .define("showTwineMarkers", true);
        // Not the old "showTouchButton": that was on by default, so every older file says true without anyone having chosen it.
        PAW_BUTTON = b.comment("The small paw button in the inventory that opens tap buttons for everything that otherwise needs a key. AUTO = only in Android launchers such as Mojo Launcher.")
                .defineEnum("pawButton", PawButton.AUTO);
        TWINE_ANIMATION = b.comment("Twining and untwining show the player streaming into the cat and bursting out of it, with a short camera glide. Off = switch at once.")
                .define("twineAnimation", true);
        b.pop();

        b.push("cinematics");
        CINEMATICS_MASTER = b.comment("Master switch for Kitty Talents 6.0 cutscenes, impact frames, and procedural cat animations. Default OFF; toggles live in-game with zero restart.")
                .define("masterEnabled", false);
        CINEMATICS_CUTSCENES = b.comment("Play anime cutscenes for Ultimate abilities, Captain Squad Rallies, Dire Awakening, Apothecat Ascension, Nine Lives Clutch, Boss Finishers, and milestones. Default OFF.")
                .define("cutscenesEnabled", false);
        CINEMATICS_IMPACT_FRAMES = b.comment("Flash high-contrast anime impact frames + manga speedlines on cat attacks. Default OFF.")
                .define("impactFramesEnabled", false);
        CINEMATICS_CAT_ANIMATIONS = b.comment("Enable procedural squash-and-stretch lunges, pounce arcs, TaCZ gun recoil & 3-phase reloading animations, happy hops, emotes, and levitation on all Talented Cats. Default OFF.")
                .define("catAnimationsEnabled", false);
        b.pop();

        b.push("presentation");
        CINEMATICS_CAMERA_EFFECTS = b.comment("Allow FOV punches, micro-screen shake, and cutscene camera zoom/tilt when cinematics are enabled.")
                .define("cameraEffectsEnabled", true);
        CINEMATICS_LETTERBOX_BARS = b.comment("Draw sleek widescreen black letterbox bars during cutscenes.")
                .define("letterboxBarsEnabled", true);
        CINEMATICS_SOUND_CUES = b.comment("Play dramatic audio cues for cutscenes, reload beats, and heavy impact frames.")
                .define("soundCuesEnabled", true);
        IMPACT_TRIGGER_MODE = b.comment("Which cat hits trigger Attack Impact Frames (CRITS_AND_KILLS, HEAVY_HITS, ALL_ATTACKS).")
                .defineEnum("impactTriggerMode", ImpactTriggerMode.CRITS_AND_KILLS);
        IMPACT_INTENSITY = b.comment("Visual and camera punch intensity for Attack Impact Frames (SUBTLE, ANIME, OVERDRIVE).")
                .defineEnum("impactIntensity", ImpactIntensity.ANIME);
        IMPACT_COOLDOWN_TICKS = b.comment("Minimum ticks between attack impact frames to keep them punchy and prevent spam (4..60). Default 26 (~1.3s).")
                .defineInRange("impactCooldownTicks", 26, 4, 60);
        b.pop();

        SPEC = b.build();
    }

    private KittyTalentsClientConfig() {}

    public static boolean isPawButtonOn() {
        if (!SPEC.isLoaded()) return false;
        PawButton paw = PAW_BUTTON.get();
        return paw == PawButton.ON || paw == PawButton.AUTO && com.kittytalents.util.Android.is();
    }

    public static boolean isTwineAnimationOn() {
        return SPEC.isLoaded() && TWINE_ANIMATION.get();
    }

    public static boolean isCinematicsMasterOn() {
        return SPEC.isLoaded() && CINEMATICS_MASTER.get();
    }

    public static boolean areCutscenesOn() {
        return isCinematicsMasterOn() && CINEMATICS_CUTSCENES.get();
    }

    public static boolean areImpactFramesOn() {
        return isCinematicsMasterOn() && CINEMATICS_IMPACT_FRAMES.get();
    }

    public static boolean areCatAnimationsOn() {
        return isCinematicsMasterOn() && CINEMATICS_CAT_ANIMATIONS.get();
    }

    public static boolean areCameraEffectsOn() {
        return isCinematicsMasterOn() && CINEMATICS_CAMERA_EFFECTS.get();
    }

    public static boolean areLetterboxBarsOn() {
        return areCutscenesOn() && CINEMATICS_LETTERBOX_BARS.get();
    }

    public static boolean areSoundCuesOn() {
        return isCinematicsMasterOn() && CINEMATICS_SOUND_CUES.get();
    }

    public static void enableAllCinematicsLive(boolean enabled) {
        if (!SPEC.isLoaded()) return;
        CINEMATICS_MASTER.set(enabled);
        if (enabled && !CINEMATICS_CUTSCENES.get()
                && !CINEMATICS_IMPACT_FRAMES.get()
                && !CINEMATICS_CAT_ANIMATIONS.get()) {
            CINEMATICS_CUTSCENES.set(true);
            CINEMATICS_IMPACT_FRAMES.set(true);
            CINEMATICS_CAT_ANIMATIONS.set(true);
        }
        SPEC.save();
    }

    public static void save() {
        if (SPEC.isLoaded()) {
            SPEC.save();
        }
    }
}
