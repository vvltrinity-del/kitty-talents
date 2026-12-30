package com.kittytalents.client.twine;

import com.kittytalents.ability.CatAbilities;
import com.kittytalents.ability.CatAbility;
import com.kittytalents.compat.tacz.TacZCompat;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.network.PacketHandler;
import com.kittytalents.network.PacketTeamCommand;
import com.kittytalents.network.PacketTwineAction;
import com.kittytalents.network.PacketTwineInput;
import com.kittytalents.registry.ModSounds;
import com.kittytalents.talent.Talents;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Twine input: key mappings, and each client tick while twined, reading movement/combat keys, predicting the cat's
 * jump / pounce / dodge locally, and sending {@link PacketTwineInput} to the server (which is authoritative).
 * The player's own movement is suppressed and vanilla entity attacks are cancelled while twined.
 */
@Mod.EventBusSubscriber(modid = "kittytalents", value = Dist.CLIENT)
public final class TwineInput {
    public static KeyMapping KEY_TWINE;
    public static KeyMapping KEY_UNTWINE;
    public static KeyMapping KEY_DODGE;
    public static KeyMapping KEY_SYNERGY;
    public static KeyMapping KEY_ABILITY_1;
    public static KeyMapping KEY_ABILITY_2;
    public static KeyMapping KEY_ABILITY_3;
    public static KeyMapping KEY_ULTIMATE;
    public static KeyMapping KEY_EMOTE;
    /** No default key. Opens the wheel of a whistle that is carried or worn. */
    public static KeyMapping KEY_WHISTLE;
    /** See {@link com.kittytalents.core.HandsFree}. */
    public static KeyMapping KEY_CARRY, KEY_TRACKER, KEY_ORB, KEY_TREATS, KEY_CLIPBOARD;

    // Client-side repeat guards (the server has its own cooldowns)
    private static int dodgeCooldown = 0;
    private static int synergyCooldown = 0;
    private static int pounceCooldown = 0;
    private static final com.kittytalents.util.DoubleTap JUMP_TAPS = new com.kittytalents.util.DoubleTap();
    private static int flightTicks;

    /** What the touch pad can press. The next client tick handles a tap like the key. */
    public enum Tap { TWINE, UNTWINE, DODGE, SYNERGY, ABILITY_1, ABILITY_2, ABILITY_3, ULTIMATE, RELOAD, FLY, CARRY, TRACKER, ORB, TREATS, CLIPBOARD }
    private static final java.util.Set<Tap> TAPPED = java.util.EnumSet.noneOf(Tap.class);

    public static void tap(Tap tap) {
        TAPPED.add(tap);
    }

    private static boolean pressed(KeyMapping key, Tap tap) {
        return TAPPED.remove(tap) | pressed(key);
    }

    private TwineInput() {}

    static void reset() {
        dodgeCooldown = 0;
        synergyCooldown = 0;
        pounceCooldown = 0;
        TAPPED.clear();
        JUMP_TAPS.reset();
        // Keys pressed before the session would all fire at its start (an old Untwine even ended it).
        for (KeyMapping k : new KeyMapping[]{KEY_TWINE, KEY_UNTWINE, KEY_DODGE, KEY_SYNERGY, KEY_ABILITY_1, KEY_ABILITY_2, KEY_ABILITY_3, KEY_ULTIMATE, KEY_CARRY, KEY_TRACKER, KEY_ORB, KEY_TREATS, KEY_CLIPBOARD}) {
            while (pressed(k)) { }
        }
    }

    /** The effects this class put on the player; the server knows nothing of them and would never end them. */
    private static final java.util.Map<net.minecraft.world.effect.MobEffect, MobEffectInstance> VIEW_EFFECTS = new java.util.HashMap<>();

    private static void viewEffect(Minecraft mc, net.minecraft.world.effect.MobEffect effect, int ticks) {
        MobEffectInstance there = mc.player.getEffect(effect);
        if (there != null && there != VIEW_EFFECTS.get(effect)) return; // a real one
        MobEffectInstance ours = new MobEffectInstance(effect, ticks, 0, false, false, false);
        VIEW_EFFECTS.put(effect, ours);
        mc.player.forceAddEffect(ours, null);
    }

    static void clearViewEffects(Minecraft mc) {
        if (mc.player != null) VIEW_EFFECTS.forEach((effect, ours) -> {
            if (mc.player.getEffect(effect) == ours) mc.player.removeEffect(effect);
        });
        VIEW_EFFECTS.clear();
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        KEY_TWINE = key("twine", GLFW.GLFW_KEY_Z);
        KEY_UNTWINE = key("untwine", GLFW.GLFW_KEY_U);
        KEY_DODGE = key("dodge", GLFW.GLFW_KEY_LEFT_ALT);
        KEY_SYNERGY = key("synergy", GLFW.GLFW_KEY_X);
        KEY_ABILITY_1 = key("ability_1", GLFW.GLFW_KEY_V);
        KEY_ABILITY_2 = key("ability_2", GLFW.GLFW_KEY_G);
        KEY_ABILITY_3 = key("ability_3", GLFW.GLFW_KEY_B);
        KEY_ULTIMATE = key("ultimate", GLFW.GLFW_KEY_R);
        KEY_EMOTE = key("emote", GLFW.GLFW_KEY_H);
        KEY_WHISTLE = key("whistle", InputConstants.UNKNOWN.getValue());
        KEY_CARRY = key("carry", GLFW.GLFW_KEY_K);
        KEY_TRACKER = key("tracker", GLFW.GLFW_KEY_J);
        KEY_ORB = key("orb", GLFW.GLFW_KEY_O);
        KEY_TREATS = key("treats", GLFW.GLFW_KEY_Y);
        KEY_CLIPBOARD = key("clipboard", GLFW.GLFW_KEY_I);
        for (KeyMapping k : new KeyMapping[]{KEY_TWINE, KEY_UNTWINE, KEY_DODGE, KEY_SYNERGY, KEY_ABILITY_1, KEY_ABILITY_2, KEY_ABILITY_3, KEY_ULTIMATE, KEY_EMOTE, KEY_WHISTLE, KEY_CARRY, KEY_TRACKER, KEY_ORB, KEY_TREATS, KEY_CLIPBOARD}) {
            event.register(k);
        }
        TwineCamera.registerFirstPersonModelGuard();
    }

    private static KeyMapping key(String name, int glfw) {
        return new KeyMapping("key.kittytalents." + name, InputConstants.Type.KEYSYM, glfw, "key.categories.kittytalents");
    }

    /** The wheel of a whistle that is carried or worn, or a word about why not. */
    public static void openWhistle(Minecraft mc) {
        if (hasWhistle(mc.player)) com.kittytalents.client.ClientModEvents.openWhistleScreen();
        else mc.player.displayClientMessage(Component.translatable("message.kittytalents.no_whistle").withStyle(ChatFormatting.YELLOW), true);
    }

    private static void handsFree(Minecraft mc, com.kittytalents.core.HandsFree.Kind kind) {
        int cat = mc.crosshairPickEntity instanceof TalentedCat c ? c.getId() : -1;
        var block = mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b && b.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? b : null;
        PacketHandler.sendToServer(new com.kittytalents.network.PacketHandsFree(kind, cat, block == null ? null : block.getBlockPos(),
                block == null ? net.minecraft.core.Direction.UP : block.getDirection()));
    }

    private static boolean hasWhistle(net.minecraft.world.entity.player.Player player) {
        var whistle = com.kittytalents.registry.ModItems.KITTY_WHISTLE.get();
        return player.getInventory().contains(new net.minecraft.world.item.ItemStack(whistle))
                || !com.kittytalents.compat.curios.CuriosCompat.findEquippedCurio(player, whistle).isEmpty();
    }

    /** The hotbar slot the body fell asleep with, or -1. */
    private static int heldSlot = -1;

    /**
     * Start of a client tick, before the game or another mod reads the keys. While Twined the body's hands sleep too: no
     * other hotbar slot, nothing dropped or swapped. TaCZ doesn't care who the clicks belong to: it listens to the raw
     * mouse and draws a gun whenever the slot changes, so a sleeping owner could still empty a magazine into the wall.
     */
    public static void startTick(Minecraft mc) {
        com.kittytalents.client.gui.PawPanel.startTick(mc);
        if (mc.player == null || !ClientTwineState.isTwined()) {
            heldSlot = -1;
            return;
        }
        for (KeyMapping key : mc.options.keyHotbarSlots) drain(key);
        drain(mc.options.keySwapOffhand);
        drain(mc.options.keyDrop);
        drain(mc.options.keyPickItem);
        var inv = mc.player.getInventory();
        int now = inv.selected;
        if (heldSlot < 0) heldSlot = now;
        else if (now != heldSlot) inv.selected = heldSlot; // the mouse wheel
        com.kittytalents.compat.tacz.TacZCompat.lowerOwnGun(mc.player);
    }

    private static void drain(KeyMapping key) {
        while (key.consumeClick()) { }
    }

    private static boolean pressed(KeyMapping key) {
        return key != null && key.consumeClick();
    }

    /** Leaving a server or world mid-session: drop the session so the next world starts clean. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientTwineState.endLocally(Minecraft.getInstance(), false);
        com.kittytalents.client.ClientBaseAreas.clear();
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!ClientTwineState.isTwined() && !TwineMorph.cameraActive()) return;
        Input input = event.getInput();
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onClientTickStart(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) startTick(Minecraft.getInstance());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        TwineMorph.tick(mc);
        TwineWater.tick(mc);
        com.kittytalents.client.gui.PawPanel.tick(mc);
        if (mc.level == null || mc.player == null) {
            ClientTwineState.endLocally(mc, false);
            return;
        }

        if (mc.screen == null && pressed(KEY_EMOTE)) {
            mc.setScreen(new com.kittytalents.client.cinematics.CatEmoteScreen(null));
            return;
        }

        if (!ClientTwineState.isTwined()) {
            if (mc.screen == null && pressed(KEY_WHISTLE)) {
                openWhistle(mc);
                return;
            }
            if (mc.screen == null) {
                if (pressed(KEY_CARRY, Tap.CARRY)) handsFree(mc, com.kittytalents.core.HandsFree.Kind.CARRY);
                if (pressed(KEY_TRACKER, Tap.TRACKER)) handsFree(mc, com.kittytalents.core.HandsFree.Kind.TRACKER);
                if (pressed(KEY_ORB, Tap.ORB)) handsFree(mc, com.kittytalents.core.HandsFree.Kind.ORB);
                if (pressed(KEY_TREATS, Tap.TREATS)) handsFree(mc, com.kittytalents.core.HandsFree.Kind.TREATS);
                if (pressed(KEY_CLIPBOARD, Tap.CLIPBOARD)) handsFree(mc, com.kittytalents.core.HandsFree.Kind.CLIPBOARD);
            }
            if (pressed(KEY_TWINE, Tap.TWINE)) {
                if (mc.crosshairPickEntity instanceof TalentedCat targetCat) {
                    PacketHandler.sendToServer(new PacketTwineAction(targetCat.getId(), PacketTwineAction.ActionType.TWINE_START, 0.0F));
                } else {
                    mc.player.displayClientMessage(Component.literal("Look directly at an owned or trusted Talented Cat to Twine!").withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return;
        }

        TalentedCat cat = ClientTwineState.validate(mc);
        if (cat == null) return;
        ClientTwineState.recordPosition(cat);
        int catId = cat.getId();

        TwineCamera.bind(mc, cat);
        TwineCamera.syncCatRotation(cat, TwineCamera.yaw(), TwineCamera.pitch());

        if (pressed(KEY_TWINE, Tap.TWINE) || pressed(KEY_UNTWINE, Tap.UNTWINE)) {
            ClientTwineState.requestUntwine();
            return;
        }

        if (dodgeCooldown > 0) dodgeCooldown--;
        if (synergyCooldown > 0) synergyCooldown--;
        if (pounceCooldown > 0) pounceCooldown--;

        float forward = 0.0F;
        float strafe = 0.0F;
        if (mc.options.keyUp.isDown()) forward += 1.0F;
        if (mc.options.keyDown.isDown()) forward -= 1.0F;
        if (mc.options.keyLeft.isDown()) strafe += 1.0F;
        if (mc.options.keyRight.isDown()) strafe -= 1.0F;

        boolean jump = mc.options.keyJump.isDown();
        boolean attack = mc.options.keyAttack.isDown();
        boolean pounce = mc.options.keyUse.isDown();
        boolean ability1 = pressed(KEY_ABILITY_1, Tap.ABILITY_1);
        boolean ability2 = pressed(KEY_ABILITY_2, Tap.ABILITY_2);
        boolean ability3 = pressed(KEY_ABILITY_3, Tap.ABILITY_3);
        boolean tappedUltimate = TAPPED.remove(Tap.ULTIMATE), reload = TAPPED.remove(Tap.RELOAD);
        boolean ultimate = pressed(KEY_ULTIMATE);

        if (ability1) castPredicted(cat, cat.getAbilitySlot1(), PacketTeamCommand.CommandType.CAST_ABILITY_1);
        if (ability2) castPredicted(cat, cat.getAbilitySlot2(), PacketTeamCommand.CommandType.CAST_ABILITY_2);
        if (ability3) castPredicted(cat, cat.getAbilitySlot3(), PacketTeamCommand.CommandType.CAST_ABILITY_3);
        if (tappedUltimate) castPredicted(cat, cat.getAbilityUltimate(), PacketTeamCommand.CommandType.CAST_ULTIMATE);
        if (reload) PacketHandler.sendToServer(new PacketTwineAction(catId, PacketTwineAction.ActionType.RELOAD_GUN, 0.0F));
        if (ultimate) {
            // With a gun, R reloads when the magazine isn't full (Shift+R always casts the ultimate).
            if (cat.hasEquippedGun() && !mc.options.keyShift.isDown()
                    && TacZCompat.getAmmoCount(cat.getEquippedWeapon()) < TacZCompat.getMaxAmmoCount(cat.getEquippedWeapon())) {
                PacketHandler.sendToServer(new PacketTwineAction(catId, PacketTwineAction.ActionType.RELOAD_GUN, 0.0F));
            } else {
                castPredicted(cat, cat.getAbilityUltimate(), PacketTeamCommand.CommandType.CAST_ULTIMATE);
            }
        }

        boolean sneak = mc.options.keyShift.isDown();
        boolean sprint = mc.options.keySprint.isDown();
        cat.setShiftKeyDown(sneak);
        cat.setSprinting(sprint);
        cat.setTwineInput(strafe, forward);
        cat.xxa = strafe;
        cat.zza = forward;

        creativeFlight(mc, cat, jump);
        predictJump(cat, jump);
        predictPounce(cat, pounce);
        handleDodge(mc, cat, forward, strafe);

        if (pressed(KEY_SYNERGY, Tap.SYNERGY) && synergyCooldown <= 0) {
            synergyCooldown = 30;
            PacketHandler.sendToServer(new PacketTwineAction(catId, PacketTwineAction.ActionType.TEAM_SYNERGY, 0.0F));
        }

        applyPassiveViewBuffs(mc, cat);

        PacketHandler.sendToServer(new PacketTwineInput(catId, strafe, forward, jump, sprint, sneak,
                attack, pounce, ability1, ability2, Mth.wrapDegrees(TwineCamera.yaw()), TwineCamera.pitch()));

        // Keep the dormant player motionless and the mouse baseline at (0, 0).
        mc.player.setDeltaMovement(0.0D, mc.player.getDeltaMovement().y, 0.0D);
        mc.player.xxa = 0.0F;
        mc.player.zza = 0.0F;
        TwineCamera.resetPlayerMouseBaseline(mc);
    }

    /** In creative mode a double jump starts and stops flying, and so does landing. */
    private static void creativeFlight(Minecraft mc, TalentedCat cat, boolean jump) {
        boolean toggle = JUMP_TAPS.tick(jump) | TAPPED.remove(Tap.FLY);
        boolean was = cat.isTwineFlying(), fly = was;
        flightTicks = was ? flightTicks + 1 : 0;
        if (toggle) fly = !fly;
        if (!mc.player.isCreative() || was && flightTicks > 5 && cat.onGround()) fly = false;
        if (fly == was) return;
        cat.setTwineFlying(fly);
        PacketHandler.sendToServer(new PacketTwineAction(cat.getId(), PacketTwineAction.ActionType.FLY, fly ? 1.0F : 0.0F));
    }

    /** Local jump / flight / wall-leap prediction (mirrors PacketTwineInput on the server). */
    private static void predictJump(TalentedCat cat, boolean jump) {
        cat.setTwineJump(jump); // Sky Feline climb/glide runs in TalentedCat#travel, same as on the server
        if (!jump || cat.isTwineFlying() || cat.getTalentLevel(Talents.SKY_FELINE) > 0) return;
        if (cat.getTalentLevel(Talents.FELINE_AGILITY) >= 3 && !cat.onGround() && cat.horizontalCollision) {
            Vec3 motion = cat.getDeltaMovement();
            cat.setDeltaMovement(-motion.x * 0.5D, 0.45D, -motion.z * 0.5D);
            cat.hasImpulse = true;
        } else if (cat.onGround()) {
            cat.doJump();
        }
    }

    /** Local right-click pounce prediction when no gun is equipped. */
    private static void predictPounce(TalentedCat cat, boolean pounce) {
        if (!pounce || cat.hasEquippedGun() || !cat.onGround() || pounceCooldown > 0) return;
        pounceCooldown = 20;
        Vec3 look = cat.getLookAngle();
        double speed = 1.25D + cat.getTalentLevel(Talents.POUNCE) * 0.10D;
        cat.setDeltaMovement(look.x * speed, 0.48D, look.z * speed);
        cat.hasImpulse = true;
        cat.playSound(SoundEvents.FOX_BITE, 1.0F, 1.2F);
    }

    /** R1: 4-way dodge, predicted locally and confirmed by the server. */
    private static void handleDodge(Minecraft mc, TalentedCat cat, float forward, float strafe) {
        if (!pressed(KEY_DODGE, Tap.DODGE) || dodgeCooldown > 0) return;
        int cost = com.kittytalents.entity.TwineMoves.dodgeCost(cat);
        if (cat.getEnergy() < cost) {
            mc.player.displayClientMessage(Component.literal("Not enough Energy to dodge! (Need " + cost + "⚡)").withStyle(ChatFormatting.RED), true);
            return;
        }
        dodgeCooldown = 15;
        int dir;
        if (forward < 0) dir = 1;
        else if (strafe > 0) dir = 2;
        else if (strafe < 0) dir = 3;
        else if (forward > 0) dir = 0;
        else dir = 1;

        float rad = (float) Math.toRadians(Mth.wrapDegrees(TwineCamera.yaw()));
        Vec3 forwardVec = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
        Vec3 strafeVec = new Vec3(Math.cos(rad), 0, Math.sin(rad));
        Vec3 dirVec = switch (dir) {
            case 0 -> forwardVec;
            case 2 -> strafeVec;
            case 3 -> strafeVec.scale(-1.0D);
            default -> forwardVec.scale(-1.0D);
        };
        double speed = 1.15D + (cat.getTalentLevel(Talents.FELINE_AGILITY) * 0.05D);
        cat.setDeltaMovement(dirVec.x * speed, 0.22D, dirVec.z * speed);
        cat.hasImpulse = true;
        PacketHandler.sendToServer(new PacketTwineAction(cat.getId(), PacketTwineAction.ActionType.DODGE, dir));
        cat.playSound(ModSounds.CAT_DODGE.get(), 0.9F, 1.4F);
    }

    /** Passive talents that change what the player sees while looking through the cat. */
    private static void applyPassiveViewBuffs(Minecraft mc, TalentedCat cat) {
        if (cat.getTalentLevel(Talents.NIGHT_PROWLER) > 0) {
            viewEffect(mc, MobEffects.NIGHT_VISION, 220);
        }
        if (cat.getTalentLevel(Talents.AQUA_KITTY) > 0 && cat.isInWater()) {
            viewEffect(mc, MobEffects.WATER_BREATHING, 60);
            viewEffect(mc, MobEffects.DOLPHINS_GRACE, 60);
        }
        if (cat.getTalentLevel(Talents.PILLOW_CAT) > 0 || cat.getTalentLevel(Talents.CUSHION_PAWS) > 0) {
            cat.resetFallDistance();
            mc.player.resetFallDistance();
        }
    }

    /** Sends the cast and predicts the cooldown plus Pounce / Dash movement so the cat reacts immediately. */
    private static void castPredicted(TalentedCat cat, String abilityId, PacketTeamCommand.CommandType cmdType) {
        PacketHandler.sendToServer(new PacketTeamCommand(cmdType));
        if (abilityId == null || abilityId.isEmpty()) return;
        CatAbility abil = CatAbilities.get(abilityId);
        if (abil == null) return;

        long now = cat.level().getGameTime();
        long last = cat.getAbilityCooldown(abil.getId());
        if (now < last + abil.getCooldownTicks() || cat.getEnergy() < abil.getEnergyCost()) return;
        cat.setAbilityCooldown(abil.getId(), now);
        if ("pounce".equalsIgnoreCase(abil.getId()) && (cat.onGround() || cat.isInWater())) {
            int pounceTalent = Math.max(1, cat.getTalentLevel(Talents.POUNCE));
            Vec3 dir = cat.getLookAngle().scale(8.0D);
            double horizDist = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
            double horizSpeed = Math.min(2.0D, Math.max(0.8D, horizDist * 0.22D)) * (1.1D + pounceTalent * 0.06D);
            double vertSpeed = 0.52D + (pounceTalent * 0.04D);
            Vec3 horizNorm = new Vec3(dir.x, 0.0D, dir.z).normalize();
            cat.setDeltaMovement(horizNorm.x * horizSpeed, vertSpeed, horizNorm.z * horizSpeed);
            cat.hasImpulse = true;
        } else if ("feline_dash".equalsIgnoreCase(abil.getId()) || "volt_dash".equalsIgnoreCase(abil.getId())) {
            Vec3 look = cat.getLookAngle();
            cat.setDeltaMovement(look.x * 1.45D, 0.25D, look.z * 1.45D);
            cat.hasImpulse = true;
        }
    }

    @SubscribeEvent
    public static void onFog(net.minecraftforge.client.event.ViewportEvent.RenderFog event) {
        if (event.getType() != net.minecraft.world.level.material.FogType.WATER) return;
        float end = TwineWater.fogEnd(event.getFarPlaneDistance());
        if (end == event.getFarPlaneDistance()) return;
        event.setFarPlaneDistance(end);
        event.setCanceled(true); // or the change is ignored
    }

    /** The sleeping body can rest inside a block or water; its view must not cover the cat's. */
    @SubscribeEvent
    public static void onBlockOverlay(net.minecraftforge.client.event.RenderBlockScreenEffectEvent event) {
        if (ClientTwineState.isTwined()) event.setCanceled(true);
    }

    /**
     * While twined, the clicks belong to the cat (PacketTwineInput). The vanilla handling would have the sleeping body
     * throw, eat, build or mine with what it holds, and attacking that body itself gets the player kicked.
     */
    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!ClientTwineState.isTwined() && !TwineMorph.cameraActive()) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }
}
