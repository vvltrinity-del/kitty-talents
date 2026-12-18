package com.kittytalents.util;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.animal.feline.CatSoundVariant;
import net.minecraft.world.entity.animal.feline.CatSoundVariants;

/** Vanilla cat sounds. 26.x moved them into per-variant sound sets; Kitty Talents uses the classic adult set. */
public final class CatSounds {
    private CatSounds() {}

    private static CatSoundVariant.CatSoundSet set() {
        return SoundEvents.CAT_SOUNDS.get(CatSoundVariants.SoundSet.CLASSIC).adultSounds();
    }

    public static SoundEvent ambient() { return set().ambientSound().value(); }
    public static SoundEvent strayAmbient() { return set().strayAmbientSound().value(); }
    public static SoundEvent hiss() { return set().hissSound().value(); }
    public static SoundEvent hurt() { return set().hurtSound().value(); }
    public static SoundEvent death() { return set().deathSound().value(); }
    public static SoundEvent eat() { return set().eatSound().value(); }
    public static SoundEvent begForFood() { return set().begForFoodSound().value(); }
    public static SoundEvent purr() { return set().purrSound().value(); }
    public static SoundEvent purreow() { return set().purreowSound().value(); }
}
