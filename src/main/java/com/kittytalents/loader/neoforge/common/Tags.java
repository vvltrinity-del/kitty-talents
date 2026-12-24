package com.kittytalents.loader.neoforge.common;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class Tags {
    private Tags() {}

    public static final class Items {
        private Items() {}

        public static final TagKey<Item> RAW_MATERIALS = ConventionalItemTags.RAW_MATERIALS;
        public static final TagKey<Item> ORES = ConventionalItemTags.ORES;
    }
}
