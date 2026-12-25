package com.kittytalents.platform;

import com.kittytalents.KittyTalents;
import com.kittytalents.combat.status.FelineStatusHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.kittytalents.platform.registry.DeferredRegister;
import com.kittytalents.platform.registry.RegistryObject;

/** Extra data kept on entities: NeoForge's persistent data tag, and the feline statuses as a data attachment. */
public final class Attachments {
    private Attachments() {}

    public static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, KittyTalents.MODID);

    /** Feline status effects (burn, freeze, poison...) on any living entity. Saved as the holder's tag, unless empty. */
    public static final RegistryObject<AttachmentType<FelineStatusHolder>> FELINE_STATUS = TYPES.register("feline_statuses",
            () -> AttachmentType.builder(() -> new FelineStatusHolder())
                    .serialize(CompoundTag.CODEC.xmap(FelineStatusHolder::fromTag, FelineStatusHolder::toTag).fieldOf("statuses"),
                            holder -> !holder.isEmpty())
                    .build());

    /** A free-form tag that saves with the entity (players keep its PERSISTED_NBT_TAG part on death). */
    public static CompoundTag persistentData(Entity entity) {
        return entity.getPersistentData();
    }

    public static FelineStatusHolder felineStatus(LivingEntity entity) {
        return entity.getData(FELINE_STATUS.get());
    }
}
