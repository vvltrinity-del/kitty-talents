package com.kittytalents.core.living;

import com.kittytalents.core.tuning.Tuning;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * How well one cat is looked after (6.1.4): its mood from hunger, sleep and bond, the bond it slowly loses when nobody
 * cares for it, the welcome after a long time apart, and what petting heals. Neglect and tiredness only count while the
 * owner is online. Numbers are tunable under {@code "bond"} in a tuning file.
 */
public final class CatCare {
    private static final int DAY = 24000, SECOND = 20;

    public static final Tuning.Key PET_HEAL = key("care", "petting_heal_percent", 5, "Petting heals: % of max health");
    public static final Tuning.Key DECAY_AFTER = key("care", "decay_after_days", 14, "Days without care before bond drops");
    public static final Tuning.Key DECAY_POINTS = key("care", "decay_points_per_day", 2, "Bond points lost per day after that");
    public static final Tuning.Key WELCOME_AFTER = key("care", "welcome_after_days", 14, "Days apart before a welcome");
    public static final Tuning.Key HAPPY_DAMAGE = key("care", "happy_damage_mult", 1.10, "Happy: damage x");
    public static final Tuning.Key SULKY_DAMAGE = key("care", "sulky_damage_mult", 0.85, "Sulky: damage x");

    private static Tuning.Key key(String owner, String name, double def, String label) {
        return Tuning.define(CatBond.SCOPE, owner, name, def, 0, def * 10, label);
    }

    public static void init() {}

    public enum Mood {
        SULKY(0xFFF87171), CONTENT(0xFFD6D3D1), HAPPY(0xFF6EE7A0);

        public final int color;

        Mood(int color) { this.color = color; }

        public Component title() {
            return Component.translatable("mood.kittytalents." + name().toLowerCase(java.util.Locale.ROOT));
        }

        public float damage() {
            return this == HAPPY ? HAPPY_DAMAGE.f() : this == SULKY ? SULKY_DAMAGE.f() : 1.0F;
        }

        public static Mood of(int ordinal) { return values()[Math.max(0, Math.min(values().length - 1, ordinal))]; }
    }

    private final TalentedCat cat;
    /** Ticks without care, and without sleep, with the owner online. */
    private int neglect, tired;
    /** Game time the owner was last close by; 0 = not known yet. */
    private long lastTogether;
    private long petReadyAt, ignoreUntil, nextSulk;

    public CatCare(TalentedCat cat) { this.cat = cat; }

    /** Petting, feeding or playing. Ends a sulk at once. */
    public void cared() {
        neglect = 0;
        ignoreUntil = 0;
    }

    /** Petting can be spammed (the purr should be), so healing and hearts come once a second. Runs on both sides. */
    public boolean petReady() {
        long now = cat.level().getGameTime();
        if (now < petReadyAt && petReadyAt - now <= SECOND) return false;
        petReadyAt = now + SECOND;
        return true;
    }

    /** At least one heart. A downed cat needs reviving, not a head scratch. */
    public void healFromPetting() {
        if (!cat.isIncapacitated()) cat.heal(Math.max(2.0F, cat.getMaxHealth() * PET_HEAL.f() / 100.0F));
    }

    public Mood mood() {
        int score = cat.getHunger() >= 70 ? 1 : cat.getHunger() < 20 ? -2 : cat.getHunger() < 50 ? -1 : 0;
        score += tired < DAY ? 1 : tired > 4 * DAY ? -2 : tired > 2 * DAY ? -1 : 0;
        score += neglect > 7 * DAY ? -2 : neglect > 3 * DAY ? -1 : 0;
        score += cat.getBondLevel() >= 7 ? 2 : cat.getBondLevel() >= 3 ? 1 : 0;
        return score >= 2 ? Mood.HAPPY : score <= -2 ? Mood.SULKY : Mood.CONTENT;
    }

    /** Sulking with its back to you. Never in a fight: a cat that lets you die over a late dinner is a bad pet. */
    public boolean isIgnoringOwner() {
        return cat.level().getGameTime() < ignoreUntil && (cat.getTarget() == null || !cat.getTarget().isAlive());
    }

    /** Lets bond drop only so long as nobody comes back to care: being near the cat isn't care. */
    public boolean isNeglected() { return neglect > DECAY_AFTER.get() * DAY; }

    /** Server, once a second. @param owner the owner if they are online, else null */
    public void tick(Player owner) {
        if (!(cat.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (cat.ownerOnline()) {
            int rest = cat.isSleeping() ? -8 : cat.isOrderedToSit() ? -4 : 1;
            tired = Math.max(0, Math.min(6 * DAY, tired + rest * SECOND));
            if (cat.getOwnerUUID() != null) {
                neglect = Math.min(neglect + SECOND, 10000 * DAY / 10);
                int over = neglect - (int) (DECAY_AFTER.get() * DAY);
                if (over > 0 && over % DAY < SECOND) cat.setBondPoints(cat.getBondPoints() - DECAY_POINTS.i());
            }
        }
        if (owner != null && owner.level() == level && owner.isAlive() && cat.distanceToSqr(owner) < 10.0D * 10.0D) {
            if (lastTogether > 0 && now - lastTogether >= WELCOME_AFTER.get() * DAY) welcome(level, owner);
            lastTogether = now;
        }
        Mood mood = mood();
        cat.setMood(mood);
        if (mood == Mood.SULKY && owner != null && now >= nextSulk && !cat.isIncapacitated()) {
            ignoreUntil = now + 30 * SECOND;
            nextSulk = now + 300 * SECOND;
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, cat.getX(), cat.getY() + 0.7D, cat.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.0D);
            tell(owner, Component.translatable("message.kittytalents.sulks", cat.getName()));
        }
    }

    /** You were gone for weeks and it noticed. */
    private void welcome(ServerLevel level, Player owner) {
        if (cat.isIncapacitated() || cat.isTwined()) return;
        cat.playSound(ModSounds.CAT_PURR_DEEP.get(), 1.2F, 1.0F);
        level.sendParticles(ParticleTypes.HEART, cat.getX(), cat.getY() + 0.7D, cat.getZ(), 12, 0.5D, 0.4D, 0.5D, 0.05D);
        if (!cat.isOrderedToSit() && !cat.isVehicle() && !cat.isPassenger() && !cat.isCarried()) {
            Vec3 to = owner.position().subtract(cat.position());
            double flat = Math.max(0.1D, Math.sqrt(to.x * to.x + to.z * to.z)), speed = Math.min(1.1D, 0.25D + flat * 0.12D);
            cat.getLookControl().setLookAt(owner);
            cat.setDeltaMovement(to.x / flat * speed, 0.5D, to.z / flat * speed);
            cat.needsSync = true;
        }
        tell(owner, Component.translatable("message.kittytalents.welcome_home", cat.getName()));
    }

    private static void tell(Player owner, Component text) {
        owner.sendOverlayMessage(text);
    }

    public void save(CompoundTag tag) {
        tag.putInt("CareNeglect", neglect);
        tag.putInt("CareTired", tired);
        tag.putLong("CareTogether", lastTogether);
    }

    public void load(CompoundTag tag) {
        neglect = Math.max(0, tag.getIntOr("CareNeglect", 0));
        tired = Math.max(0, tag.getIntOr("CareTired", 0));
        lastTogether = tag.getLongOr("CareTogether", 0L);
    }

    /** For tests: as if this much time had passed. */
    public void pretend(int neglectTicks, int tiredTicks, long together) {
        neglect = neglectTicks;
        tired = tiredTicks;
        lastTogether = together;
    }
}
