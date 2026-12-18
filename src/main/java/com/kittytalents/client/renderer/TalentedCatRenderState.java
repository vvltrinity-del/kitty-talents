package com.kittytalents.client.renderer;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jspecify.annotations.Nullable;

/**
 * Per-frame render state of a Talented Cat (Minecraft 26.x renders from extracted states). The rig, animator and
 * layers read a lot of cat data (gear, talents, mood, one-shot animations), so the state keeps the client entity
 * itself; it is only read on the render thread, in the same frame it was extracted.
 */
public class TalentedCatRenderState extends LivingEntityRenderState {
    public @Nullable TalentedCat cat;
    public float partialTick;
    /** The local player sees through this cat's eyes (Twine first person): draw nothing. */
    public boolean hiddenFirstPerson;
    /** Name of another player Twined with this cat, shown above it; null for none. */
    public @Nullable String twiner;
}
