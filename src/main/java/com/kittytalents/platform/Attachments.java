package com.kittytalents.platform;

import com.kittytalents.KittyTalents;
import com.kittytalents.combat.status.FelineStatusHolder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Data the Forge build kept in capabilities and Entity#getPersistentData, as Fabric data attachments. Both save with
 * the entity.
 */
public final class Attachments {
    private Attachments() {}

    /** Forge's Entity#getPersistentData: a free-form tag that saves with the entity (players keep it on death). */
    public static final AttachmentType<CompoundTag> PERSISTENT_DATA = AttachmentRegistry.<CompoundTag>builder()
            .persistent(CompoundTag.CODEC)
            .initializer(CompoundTag::new)
            .copyOnDeath()
            .buildAndRegister(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "persistent_data"));

    /** Feline status effects (burn, freeze, poison...) on any living entity. Saved as the holder's tag. */
    public static final AttachmentType<FelineStatusHolder> FELINE_STATUS = AttachmentRegistry.<FelineStatusHolder>builder()
            .persistent(CompoundTag.CODEC.xmap(FelineStatusHolder::fromTag, FelineStatusHolder::toTag))
            .initializer(FelineStatusHolder::new)
            .buildAndRegister(Identifier.fromNamespaceAndPath(KittyTalents.MODID, "feline_statuses"));

    public static CompoundTag persistentData(Entity entity) {
        return entity.getAttachedOrCreate(PERSISTENT_DATA);
    }

    public static FelineStatusHolder felineStatus(LivingEntity entity) {
        return entity.getAttachedOrCreate(FELINE_STATUS);
    }

    public static void init() {
        // Loading the class registers the attachment types.
    }
}
