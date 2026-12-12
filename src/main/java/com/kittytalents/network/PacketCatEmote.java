package com.kittytalents.network;

import com.kittytalents.cinematics.CinematicEventType;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client -> Server request to have nearby owned (or trusted) cats perform a synchronized emote animation
 * with matching particles and feline sound cues.
 */
public final class PacketCatEmote extends PacketBase {
    public enum Emote {
        SALUTE("salute", "Salute", CinematicEventType.ANIM_EMOTE_SALUTE, 0xFFFACC15),
        VICTORY_FLIP("flip", "Victory Flip", CinematicEventType.ANIM_EMOTE_FLIP, 0xFF38BDF8),
        HAPPY_ROLL("roll", "Happy Roll", CinematicEventType.ANIM_EMOTE_ROLL, 0xFFF472B6),
        TACTICAL_CROUCH("crouch", "Tactical Crouch", CinematicEventType.ANIM_EMOTE_CROUCH, 0xFF22D3EE);

        private final String commandKey;
        private final String displayName;
        private final CinematicEventType eventType;
        private final int accentArgb;

        Emote(String commandKey, String displayName, CinematicEventType eventType, int accentArgb) {
            this.commandKey = commandKey;
            this.displayName = displayName;
            this.eventType = eventType;
            this.accentArgb = accentArgb;
        }

        public String commandKey() {
            return commandKey;
        }

        public String displayName() {
            return displayName;
        }

        public CinematicEventType eventType() {
            return eventType;
        }

        public int accentArgb() {
            return accentArgb;
        }

        public static Emote fromOrdinal(int ordinal) {
            Emote[] vals = values();
            return (ordinal >= 0 && ordinal < vals.length) ? vals[ordinal] : SALUTE;
        }

        public static Emote fromName(String name) {
            if (name == null) return null;
            String key = name.trim().toLowerCase(Locale.ROOT);
            for (Emote e : values()) {
                if (e.commandKey.equals(key) || e.name().toLowerCase(Locale.ROOT).equals(key)) {
                    return e;
                }
            }
            return null;
        }
    }

    private static final double RANGE = 16.0D;
    private static final long COOLDOWN_TICKS = 15L;
    private static final Map<UUID, Long> LAST_EMOTE_TICK = new ConcurrentHashMap<>();

    private final Emote emote;

    public PacketCatEmote(Emote emote) {
        this.emote = emote != null ? emote : Emote.SALUTE;
    }

    public PacketCatEmote(FriendlyByteBuf buf) {
        this.emote = Emote.fromOrdinal(buf.readVarInt());
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(emote.ordinal());
    }

    public Emote emote() {
        return emote;
    }

    @Override
    protected void handleServer(ServerPlayer sender) {
        apply(sender, emote);
    }

    /**
     * Triggers the requested emote on all nearby alive cats owned by or trusting {@code sender}.
     * Returns the number of cats that responded (0 if rate-limited or none in range).
     */
    public static int apply(ServerPlayer sender, Emote emote) {
        if (sender == null || emote == null || !(sender.level() instanceof ServerLevel serverLevel)) {
            return 0;
        }
        long now = serverLevel.getGameTime();
        Long last = LAST_EMOTE_TICK.get(sender.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS && now >= last) {
            return 0;
        }

        List<TalentedCat> cats = serverLevel.getEntitiesOfClass(
                TalentedCat.class,
                sender.getBoundingBox().inflate(RANGE),
                c -> c.isAlive() && c.isTame() && !c.isIncapacitated()
                        && (sender.getUUID().equals(c.getOwnerUUID()) || c.isTrusted(sender.getUUID()))
        );

        if (cats.isEmpty()) {
            sender.displayClientMessage(
                    Component.translatable("message.kittytalents.emote.none").withStyle(ChatFormatting.YELLOW),
                    true
            );
            return 0;
        }

        LAST_EMOTE_TICK.put(sender.getUUID(), now);
        ParticleOptions particle = particleFor(emote);
        SoundEvent sound = soundFor(emote);
        float pitch = pitchFor(emote);

        for (TalentedCat cat : cats) {
            PacketHandler.sendNear(cat, 28.0D, new PacketCinematicEvent(
                    emote.eventType(),
                    cat.getId(),
                    emote.accentArgb(),
                    emote.displayName(),
                    cat.getDisplayName().getString(),
                    1.0F,
                    true // forceEmote: player-commanded emotes always animate smoothly
            ));
            serverLevel.sendParticles(particle, cat.getX(), cat.getY() + 0.55D, cat.getZ(), 5, 0.25D, 0.2D, 0.25D, 0.02D);
            cat.playSound(sound, 0.65F, pitch);
        }

        if (LAST_EMOTE_TICK.size() > 512) {
            LAST_EMOTE_TICK.clear();
        }
        return cats.size();
    }

    private static ParticleOptions particleFor(Emote emote) {
        return switch (emote) {
            case SALUTE -> ParticleTypes.END_ROD;
            case VICTORY_FLIP -> ParticleTypes.HAPPY_VILLAGER;
            case HAPPY_ROLL -> ParticleTypes.HEART;
            case TACTICAL_CROUCH -> ParticleTypes.ELECTRIC_SPARK;
        };
    }

    private static SoundEvent soundFor(Emote emote) {
        return switch (emote) {
            case SALUTE -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case VICTORY_FLIP -> SoundEvents.CAT_PURREOW;
            case HAPPY_ROLL -> SoundEvents.CAT_PURR;
            case TACTICAL_CROUCH -> SoundEvents.LEVER_CLICK;
        };
    }

    private static float pitchFor(Emote emote) {
        return switch (emote) {
            case SALUTE -> 1.35F;
            case VICTORY_FLIP -> 1.25F;
            case HAPPY_ROLL -> 1.05F;
            case TACTICAL_CROUCH -> 1.65F;
        };
    }
}
