package com.kittytalents.loader;

import com.kittytalents.KittyTalents;
import com.kittytalents.combat.status.FelineStatusHolder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Data the mod keeps on other entities, saved with them. */
public final class Attachments {
    private Attachments() {}

    /** Where Fabric saves attachments in an entity's NBT. */
    public static final String NBT_KEY = net.fabricmc.fabric.api.attachment.v1.AttachmentTarget.NBT_ATTACHMENT_KEY;

    /** NeoForge's Entity#getPersistentData: a free-form tag (players keep it on death). */
    public static final AttachmentType<CompoundTag> PERSISTENT_DATA = AttachmentRegistry.<CompoundTag>builder()
            .persistent(CompoundTag.CODEC)
            .initializer(CompoundTag::new)
            .copyOnDeath()
            .buildAndRegister(ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "persistent_data"));

    /** The feline statuses (Bleed, Catnip Poison...) on any living entity. */
    public static final AttachmentType<FelineStatusHolder> FELINE_STATUS = AttachmentRegistry.<FelineStatusHolder>builder()
            .persistent(CompoundTag.CODEC.xmap(Attachments::statusFromTag, h -> h.serializeNBT(null)))
            .initializer(FelineStatusHolder::new)
            .buildAndRegister(ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "feline_statuses"));

    private static FelineStatusHolder statusFromTag(CompoundTag tag) {
        FelineStatusHolder holder = new FelineStatusHolder();
        holder.deserializeNBT(null, tag);
        return holder;
    }

    public static CompoundTag persistentData(Entity entity) {
        return entity.getAttachedOrCreate(PERSISTENT_DATA);
    }

    /** Loading the class registers the attachments. */
    public static void init() {}
}
