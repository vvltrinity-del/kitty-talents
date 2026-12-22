package com.kittytalents.combat.status;

import com.kittytalents.KittyTalents;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/** The feline statuses (Bleed, Catnip Poison...) on a living entity, saved with it as a data attachment. */
public final class FelineStatusProvider {
    private FelineStatusProvider() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, KittyTalents.MODID);

    public static final Supplier<AttachmentType<FelineStatusHolder>> STATUSES = ATTACHMENTS.register("feline_statuses",
            () -> AttachmentType.serializable(FelineStatusHolder::new).build());

    /** The entity's statuses, created when missing. */
    public static IFelineStatusCapability of(LivingEntity entity) {
        return entity.getData(STATUSES);
    }

    /** The entity's statuses, or null if it never had any (so reading them adds no save data). */
    @Nullable
    public static IFelineStatusCapability existing(LivingEntity entity) {
        return entity.getExistingData(STATUSES).orElse(null);
    }
}
