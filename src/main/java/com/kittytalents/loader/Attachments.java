package com.kittytalents.loader;

import com.kittytalents.KittyTalents;
import com.kittytalents.combat.status.FelineStatusHolder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** Data the mod keeps on other entities, saved with them. */
public final class Attachments {
    private Attachments() {}

    /** Where Fabric saves attachments in an entity's NBT. */
    public static final String NBT_KEY = net.fabricmc.fabric.api.attachment.v1.AttachmentTarget.NBT_ATTACHMENT_KEY;

    /** Forge's Entity#getPersistentData: a free-form tag (players keep it on death). */
    public static final AttachmentType<CompoundTag> PERSISTENT_DATA = AttachmentRegistry.<CompoundTag>builder()
            .persistent(CompoundTag.CODEC)
            .initializer(CompoundTag::new)
            .copyOnDeath()
            .buildAndRegister(new ResourceLocation(KittyTalents.MODID, "persistent_data"));

    /** The feline statuses (Bleed, Catnip Poison...) on any living entity. */
    public static final AttachmentType<FelineStatusHolder> FELINE_STATUS = AttachmentRegistry.<FelineStatusHolder>builder()
            .persistent(CompoundTag.CODEC.xmap(Attachments::statusFromTag, FelineStatusHolder::serializeNBT))
            .initializer(FelineStatusHolder::new)
            .buildAndRegister(new ResourceLocation(KittyTalents.MODID, "feline_statuses"));

    private static FelineStatusHolder statusFromTag(CompoundTag tag) {
        FelineStatusHolder holder = new FelineStatusHolder();
        holder.deserializeNBT(tag);
        return holder;
    }

    /** Loading the class registers the attachments. */
    public static void init() {}
}
