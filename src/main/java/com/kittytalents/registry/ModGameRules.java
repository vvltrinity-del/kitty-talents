package com.kittytalents.registry;

import com.kittytalents.KittyTalents;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;
import com.kittytalents.platform.registry.DeferredRegister;
import com.kittytalents.platform.registry.RegistryObject;

/**
 * Per-world game rules (5.0). Minecraft 26.x keeps game rules in a registry, so their names are now
 * {@code kittytalents:cat_death}, {@code kittytalents:follower_limit} and {@code kittytalents:bleed_out_seconds}.
 * <ul>
 * <li>cat_death (default false): a downed cat bleeds out unless revived in time. Off keeps cats safe as before.</li>
 * <li>bleed_out_seconds (default 60, at least 5): how long that is.</li>
 * <li>follower_limit (default 4, 0 = no limit): how many cats can follow one player at once.
 * Only Follow, Tactical and Support count; working, guarding, wandering, staying and sitting cats don't.</li>
 * </ul>
 */
public final class ModGameRules {
    private ModGameRules() {}

    public static final DeferredRegister<GameRule<?>> GAME_RULES = DeferredRegister.create(Registries.GAME_RULE, KittyTalents.MODID);

    public static final RegistryObject<GameRule<Boolean>> CAT_DEATH = GAME_RULES.register("cat_death", () -> bool(false));
    public static final RegistryObject<GameRule<Integer>> FOLLOWER_LIMIT = GAME_RULES.register("follower_limit", () -> integer(4, 0, 1000));
    public static final RegistryObject<GameRule<Integer>> BLEED_OUT_SECONDS = GAME_RULES.register("bleed_out_seconds", () -> integer(60, 5, 3600));

    /** New players get the Cat Field Guide and a few treats. */
    public static final RegistryObject<GameRule<Boolean>> STARTER_KIT = GAME_RULES.register("starter_kit", () -> bool(true));

    public static boolean starterKit(Level level) {
        return level instanceof ServerLevel sl && sl.getGameRules().get(STARTER_KIT.get());
    }

    private static GameRule<Boolean> bool(boolean def) {
        return new GameRule<>(GameRuleCategory.MOBS, GameRuleType.BOOL, BoolArgumentType.bool(),
                GameRuleTypeVisitor::visitBoolean, Codec.BOOL, b -> b ? 1 : 0, def, FeatureFlagSet.of());
    }

    private static GameRule<Integer> integer(int def, int min, int max) {
        return new GameRule<>(GameRuleCategory.MOBS, GameRuleType.INT, IntegerArgumentType.integer(min, max),
                GameRuleTypeVisitor::visitInteger, Codec.intRange(min, max), i -> i, def, FeatureFlagSet.of());
    }

    /** False on the client (rules live on the server). */
    public static boolean catDeath(Level level) {
        return level instanceof ServerLevel sl && sl.getGameRules().get(CAT_DEATH.get());
    }

    /** 0 = no limit; 0 on the client. */
    public static int followerLimit(Level level) {
        return level instanceof ServerLevel sl ? sl.getGameRules().get(FOLLOWER_LIMIT.get()) : 0;
    }

    public static int bleedOutTicks(Level level) {
        int seconds = level instanceof ServerLevel sl ? sl.getGameRules().get(BLEED_OUT_SECONDS.get()) : 60;
        return Math.max(5, seconds) * 20;
    }
}
