package com.kittytalents.client.twine;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * A copy of a player that exists on this client for under a second and flies into the cat (Twine) or out of it (Untwine),
 * while the real body is hidden. {@link TwineMorph} makes it, moves it and takes it away; the server never hears of it.
 */
public final class TwineGhost extends RemotePlayer {
    /** Ticks: the lift before the flight into the cat, that flight, and the flight out of it. */
    static final int LIFT = 4, FLY_IN = 9, FLY_OUT = 10;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static int nextId = -1_000_000; // never an id the server uses

    final Player body;
    final boolean in;
    /** How long it is shown; the player's own stays until the camera is back in their head. */
    final int life;
    private final Entity cat;
    private final Vec3 from;
    private final float fromYaw;
    private final PlayerInfo info;
    int age;

    TwineGhost(ClientLevel level, Player body, Entity cat, boolean in, int life) {
        super(level, new GameProfile(body.getGameProfile().getId(), body.getGameProfile().getName()));
        this.body = body;
        this.cat = cat;
        this.in = in;
        this.life = life;
        this.from = in ? body.position() : heart();
        this.fromYaw = body.yBodyRot;
        var net = Minecraft.getInstance().getConnection();
        this.info = net == null ? null : net.getPlayerInfo(body.getUUID());
        setId(nextId--);
        setUUID(UUID.randomUUID()); // two entities can't share one
        for (EquipmentSlot slot : SLOTS) setItemSlot(slot, body.getItemBySlot(slot).copy());
        setMainArm(body.getMainArm());
        getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, body.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION));
        place();
        setOldPosAndRot();
        yBodyRotO = yBodyRot;
        yHeadRotO = yHeadRot;
    }

    @Override
    protected PlayerInfo getPlayerInfo() {
        return info; // the skin of the player it copies
    }

    /** No name tag, and nothing vanilla does with a player: {@link TwineMorph} moves it. */
    @Override
    public boolean isVehicle() {
        return true;
    }

    @Override
    public void tick() {
    }

    int catId() {
        return cat.getId();
    }

    int flight() {
        return in ? LIFT + FLY_IN : FLY_OUT;
    }

    /** The cat's middle: where the player goes in and comes out. */
    Vec3 heart() {
        return cat.position().add(0.0D, cat.getBbHeight() * 0.5D, 0.0D);
    }

    void step() {
        age++;
        setOldPosAndRot();
        yBodyRotO = yBodyRot;
        yHeadRotO = yHeadRot;
        place();
    }

    private void place() {
        Vec3 at;
        float turn;
        if (in) {
            float lift = smooth(age / (float) LIFT), fly = smooth((age - LIFT) / (float) FLY_IN);
            Vec3 up = from.add(0.0D, 0.45D * lift, 0.0D);
            at = up.lerp(heart(), fly).add(0.0D, Math.sin(Math.PI * fly) * 0.7D, 0.0D);
            turn = 60.0F * lift + 540.0F * fly;
        } else {
            float fly = smooth(age / (float) FLY_OUT);
            at = from.lerp(body.position(), fly).add(0.0D, Math.sin(Math.PI * fly) * 0.9D, 0.0D);
            turn = 540.0F * (1.0F - fly);
        }
        setPos(at);
        float yaw = (in ? fromYaw : body.getYRot()) + turn;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    /** How big it is drawn, x/z and y: stretched at the lift, a spark inside the cat, and a little bounce on landing. */
    float[] size(float partialTick) {
        float t = age + partialTick;
        if (in) {
            float lift = smooth(t / LIFT), fly = Mth.clamp((t - LIFT) / FLY_IN, 0.0F, 1.0F);
            float s = Mth.lerp(fly * fly, 1.0F, 0.06F), stretch = 0.12F * lift * (1.0F - fly);
            return new float[]{s * (1.0F - stretch), s * (1.0F + stretch)};
        }
        float s = Mth.lerp(smooth(t / (FLY_OUT * 0.85F)), 0.06F, 1.0F);
        float land = Mth.clamp((t - FLY_OUT * 0.7F) / 6.0F, 0.0F, 1.0F), bounce = (float) Math.sin(land * Math.PI * 2.0D) * 0.14F * (1.0F - land);
        return new float[]{s * (1.0F - bounce), s * (1.0F + bounce)};
    }

    static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
