package com.kittytalents.client.cinematics;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.config.KittyTalentsClientConfig;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.network.PacketCatEmote;
import com.kittytalents.network.PacketHandler;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Locale;

@Mod.EventBusSubscriber(modid = "kittytalents", value = Dist.CLIENT)
public final class CinematicsClientCommands {
    private CinematicsClientCommands() {}

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("ktcinematics")
                        .executes(ctx -> { openMenuNextTick(); return 1; })
                        .then(Commands.literal("menu").executes(ctx -> { openMenuNextTick(); return 1; }))
                        .then(Commands.literal("on").executes(ctx -> {
                            KittyTalentsClientConfig.enableAllCinematicsLive(true);
                            ctx.getSource().sendSuccess(() -> Component.literal("[Kitty Talents] ")
                                    .withStyle(ChatFormatting.GOLD)
                                    .append(Component.literal("Cinematics enabled live.").withStyle(ChatFormatting.GREEN)), false);
                            return 1;
                        }))
                        .then(Commands.literal("off").executes(ctx -> {
                            KittyTalentsClientConfig.enableAllCinematicsLive(false);
                            ctx.getSource().sendSuccess(() -> Component.literal("[Kitty Talents] ")
                                    .withStyle(ChatFormatting.GOLD)
                                    .append(Component.literal("Cinematics disabled live.").withStyle(ChatFormatting.RED)), false);
                            return 1;
                        }))
                        .then(Commands.literal("status").executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "[Kitty Talents 6.1 Cinematics] Master=" + KittyTalentsClientConfig.isCinematicsMasterOn()
                                            + " | Cutscenes=" + KittyTalentsClientConfig.areCutscenesOn()
                                            + " | ImpactFrames=" + KittyTalentsClientConfig.areImpactFramesOn()
                                            + " | CatAnimations=" + KittyTalentsClientConfig.areCatAnimationsOn()
                                            + " | Mode=" + KittyTalentsClientConfig.IMPACT_TRIGGER_MODE.get().label()
                                            + " | Spacing=" + KittyTalentsClientConfig.IMPACT_COOLDOWN_TICKS.get() + "t"
                                            + " | Intensity=" + KittyTalentsClientConfig.IMPACT_INTENSITY.get().label()
                            ).withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        }))
                        .then(Commands.literal("preview")
                                .then(Commands.literal("impact")
                                        .executes(ctx -> triggerImpactPreview("claw"))
                                        .then(Commands.argument("style", StringArgumentType.word())
                                                .executes(ctx -> triggerImpactPreview(StringArgumentType.getString(ctx, "style")))))
                                .then(Commands.literal("cutscene")
                                        .executes(ctx -> triggerCutscenePreview("ultimate"))
                                        .then(Commands.argument("scene", StringArgumentType.word())
                                                .executes(ctx -> triggerCutscenePreview(StringArgumentType.getString(ctx, "scene")))))
                                .then(Commands.literal("anim")
                                        .executes(ctx -> triggerAnimPreview("claw"))
                                        .then(Commands.argument("clip", StringArgumentType.word())
                                                .executes(ctx -> triggerAnimPreview(StringArgumentType.getString(ctx, "clip"))))))
        );

        dispatcher.register(
                Commands.literal("ktemote")
                        .executes(ctx -> {
                            pendingScreen = () -> new CatEmoteScreen(null);
                            return 1;
                        })
                        .then(Commands.literal("salute").executes(ctx -> sendEmote(PacketCatEmote.Emote.SALUTE)))
                        .then(Commands.literal("flip").executes(ctx -> sendEmote(PacketCatEmote.Emote.VICTORY_FLIP)))
                        .then(Commands.literal("roll").executes(ctx -> sendEmote(PacketCatEmote.Emote.HAPPY_ROLL)))
                        .then(Commands.literal("crouch").executes(ctx -> sendEmote(PacketCatEmote.Emote.TACTICAL_CROUCH)))
        );
    }

    private static int sendEmote(PacketCatEmote.Emote emote) {
        PacketHandler.sendToServer(new PacketCatEmote(emote));
        return 1;
    }

    private static java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> pendingScreen;

    /** Called each client tick so command-triggered screens open after ChatScreen finishes closing. */
    public static void openPendingScreen(Minecraft mc) {
        var next = pendingScreen;
        if (next != null) {
            pendingScreen = null;
            mc.gui.setScreen(next.get());
        }
    }

    private static void openMenuNextTick() {
        pendingScreen = () -> new KittyTalentsSettingsScreen(null);
    }

    private static int triggerAnimPreview(String clipName) {
        Minecraft mc = Minecraft.getInstance();
        GeckoLibReloadBridge.SkeletalClip clip = switch (clipName.toLowerCase(Locale.ROOT)) {
            case "reload" -> GeckoLibReloadBridge.SkeletalClip.GUN_RELOAD;
            case "pounce", "leap" -> GeckoLibReloadBridge.SkeletalClip.POUNCE_LEAP;
            case "recoil", "gun", "shoot" -> GeckoLibReloadBridge.SkeletalClip.GUN_RECOIL;
            case "pet", "knead" -> GeckoLibReloadBridge.SkeletalClip.PET_BOUNCE;
            case "ascend", "levitate", "ultimate" -> GeckoLibReloadBridge.SkeletalClip.ASCEND_LEVITATE;
            case "salute" -> GeckoLibReloadBridge.SkeletalClip.EMOTE_SALUTE;
            case "flip" -> GeckoLibReloadBridge.SkeletalClip.EMOTE_FLIP;
            case "roll" -> GeckoLibReloadBridge.SkeletalClip.EMOTE_ROLL;
            case "crouch" -> GeckoLibReloadBridge.SkeletalClip.EMOTE_CROUCH;
            case "dodge" -> GeckoLibReloadBridge.SkeletalClip.DODGE;
            case "cast" -> GeckoLibReloadBridge.SkeletalClip.ABILITY_CAST;
            case "groom" -> GeckoLibReloadBridge.SkeletalClip.GROOM;
            default -> GeckoLibReloadBridge.SkeletalClip.CLAW_LUNGE;
        };
        if (mc.level != null && mc.player != null) {
            List<TalentedCat> cats = mc.level.getEntitiesOfClass(TalentedCat.class, mc.player.getBoundingBox().inflate(24.0D));
            for (TalentedCat cat : cats) GeckoLibReloadBridge.triggerClip(cat.getId(), clip, true);
        }
        return 1;
    }

    private static int triggerImpactPreview(String style) {
        CinematicEventType type = switch (style.toLowerCase(Locale.ROOT)) {
            case "pounce" -> CinematicEventType.IMPACT_POUNCE;
            case "gun", "tacz" -> CinematicEventType.IMPACT_GUN;
            case "arcane", "magic" -> CinematicEventType.IMPACT_ARCANE;
            default -> CinematicEventType.IMPACT_CLAW;
        };
        ImpactFrameRenderer.trigger(type, type.defaultAccentArgb(), 16.0F, true, true);
        return 1;
    }

    private static int triggerCutscenePreview(String scene) {
        Minecraft mc = Minecraft.getInstance();
        int catId = -1;
        if (mc.level != null && mc.player != null) {
            List<TalentedCat> cats = mc.level.getEntitiesOfClass(TalentedCat.class, mc.player.getBoundingBox().inflate(24.0D));
            if (!cats.isEmpty()) catId = cats.get(0).getId();
        }
        String key = scene.toLowerCase(Locale.ROOT);
        CinematicEventType type;
        String title, sub;
        int color;
        switch (key) {
            case "ultimate", "ult" -> { type = CinematicEventType.ULTIMATE_CAST; title = "SOUL FLAME BARRAGE"; sub = "Fire Ultimate - Preview"; color = 0xFFF97316; }
            case "rally", "captain" -> { type = CinematicEventType.CAPTAIN_RALLY; title = "FOCUS FIRE"; sub = "Captain Squad Combo - Preview"; color = 0xFFF59E0B; }
            case "ascension", "mythic" -> { type = CinematicEventType.APOTHECAT_ASCENSION; title = "MYTHIC ASCENSION"; sub = "Mythic Nekomata - Preview"; color = 0xFFFF8000; }
            case "ninelives", "revive" -> { type = CinematicEventType.NINE_LIVES_CLUTCH; title = "NINE LIVES"; sub = "Defied Death - Preview"; color = 0xFFFACC15; }
            case "finisher", "boss" -> { type = CinematicEventType.BOSS_FINISHER; title = "BOSS VANQUISHED"; sub = "Finisher Preview"; color = 0xFFEF4444; }
            case "milestone", "level" -> { type = CinematicEventType.LEVEL_MILESTONE; title = "LEVEL 50"; sub = "Milestone Preview"; color = 0xFF38BDF8; }
            case "tame", "companion" -> { type = CinematicEventType.NEW_COMPANION; title = "NEW COMPANION"; sub = "Bond Preview"; color = 0xFFF472B6; }
            default -> { type = CinematicEventType.DIRE_AWAKENING; title = "DIRE AWAKENING"; sub = "The Feline Beast Unleashed"; color = 0xFFDC2626; }
        }
        CutsceneDirector.play(type, catId, color, title, sub, 1.5F, true);
        if (catId >= 0) GeckoLibReloadBridge.triggerEvent(catId, CinematicEventType.ANIM_ASCEND_LEVITATE, true);
        return 1;
    }
}
