package com.kittytalents.compat.jade;

import com.kittytalents.KittyTalents;
import com.kittytalents.block.*;
import com.kittytalents.compat.tacz.TacZCompat;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public class KittyJadePlugin implements IWailaPlugin {
    public static final ResourceLocation CAT_INFO = ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "cat_info");
    public static final ResourceLocation AUTOMATION_INFO = ResourceLocation.fromNamespaceAndPath(KittyTalents.MODID, "automation_info");

    /** The block entities sync on changes only, so the client's copy of the progress stood still at 0%. */
    @Override
    public void register(snownee.jade.api.IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PROGRESS_DATA, KittyHabitatBlockEntity.class);
        registration.registerBlockDataProvider(PROGRESS_DATA, TreatOvenBlockEntity.class);
        registration.registerBlockDataProvider(PROGRESS_DATA, KittenIncubatorBlockEntity.class);
    }

    private static final snownee.jade.api.IServerDataProvider<BlockAccessor> PROGRESS_DATA = new snownee.jade.api.IServerDataProvider<>() {
        @Override
        public void appendServerData(net.minecraft.nbt.CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof KittyHabitatBlockEntity h) data.putInt(PERCENT, h.getProgress() * 100 / Math.max(1, h.getMaxProgress()));
            if (accessor.getBlockEntity() instanceof TreatOvenBlockEntity o) data.putInt(PERCENT, o.getCookProgress() * 100 / Math.max(1, o.getMaxCookProgress()));
            if (accessor.getBlockEntity() instanceof KittenIncubatorBlockEntity i && i.isWorking()) data.putInt(SECONDS, i.secondsLeft());
        }

        @Override
        public ResourceLocation getUid() {
            return AUTOMATION_INFO;
        }
    };
    private static final String PERCENT = "KittyPercent";
    private static final String SECONDS = "KittySeconds";

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(new CatInfoProvider(), TalentedCat.class);
        AutomationBlockProvider blockProvider = new AutomationBlockProvider();
        registration.registerBlockComponent(blockProvider, KittyHabitatBlock.class);
        registration.registerBlockComponent(blockProvider, KittyWorkStationBlock.class);
        registration.registerBlockComponent(blockProvider, TreatOvenBlock.class);
        registration.registerBlockComponent(blockProvider, KittenIncubatorBlock.class);
    }

    public static class CatInfoProvider implements IEntityComponentProvider {
        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (accessor.getEntity() instanceof TalentedCat cat) {
                tooltip.add(Component.literal("Lv." + cat.getCatLevel() + " [" + cat.getProductionTier().getDisplayName() + " Tier]")
                        .withStyle(ChatFormatting.GOLD));
                tooltip.add(Component.literal("Mode: " + cat.getCatMode().name() + " | Hunger: " + cat.getHunger() + "/120")
                        .withStyle(ChatFormatting.AQUA));
                if (cat.getCatMode() == CatMode.WORK || cat.getCatJob() != com.kittytalents.work.CatJob.NONE) {
                    tooltip.add(Component.literal("Job: " + cat.getCatJob().getDisplayName() + " (" + cat.getWorkStatus() + ")")
                            .withStyle(cat.isClockedIn() ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
                }
                if (cat.isExpecting()) {
                    tooltip.add(Component.literal("Kitten in " + com.kittytalents.util.TimeText.clock(cat.getKittenSeconds()))
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                ItemStack weapon = cat.getEquippedWeapon();
                if (!weapon.isEmpty()) {
                    if (TacZCompat.isGun(weapon)) {
                        int cur = TacZCompat.getAmmoCount(weapon);
                        int max = TacZCompat.getMaxAmmoCount(weapon);
                        tooltip.add(Component.literal("Gun: " + weapon.getHoverName().getString() + " [" + cur + "/" + max + "]")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
                    } else {
                        tooltip.add(Component.literal("Weapon: " + weapon.getHoverName().getString())
                                .withStyle(ChatFormatting.WHITE));
                    }
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return CAT_INFO;
        }
    }

    public static class AutomationBlockProvider implements IBlockComponentProvider {
        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlockEntity() instanceof KittyHabitatBlockEntity habitat) {
                if (habitat.getAssignedCatUUID() != null || habitat.hasStoredCat()) {
                    tooltip.add(Component.literal("Worker: " + habitat.getAssignedCatName() + " [" + habitat.getAssignedCatResourceTier().getDisplayName() + "]")
                            .withStyle(ChatFormatting.GREEN));
                    int pct = accessor.getServerData().getInt(PERCENT);
                    tooltip.add(Component.literal("Status: " + habitat.getStatusMessage() + " (" + pct + "%)")
                            .withStyle(ChatFormatting.AQUA));
                } else {
                    tooltip.add(Component.literal("Idle - Assign Cat with Work Clipboard").withStyle(ChatFormatting.GRAY));
                }
            } else if (accessor.getBlockEntity() instanceof KittyWorkStationBlockEntity station) {
                int count = station.getBoundWorkerNames().size();
                tooltip.add(Component.literal("Bound Workers: " + count).withStyle(ChatFormatting.GOLD));
                for (String name : station.getBoundWorkerNames()) {
                    tooltip.add(Component.literal(" • " + name).withStyle(ChatFormatting.AQUA));
                }
            } else if (accessor.getBlockEntity() instanceof KittenIncubatorBlockEntity) {
                boolean working = accessor.getServerData().contains(SECONDS);
                tooltip.add(Component.literal(working ? "Kitten in " + com.kittytalents.util.TimeText.clock(accessor.getServerData().getInt(SECONDS))
                        : "Needs cat food and catnip").withStyle(working ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
            } else if (accessor.getBlockEntity() instanceof TreatOvenBlockEntity oven) {
                int pct = accessor.getServerData().getInt(PERCENT);
                tooltip.add(Component.literal("Baking Progress: " + pct + "%").withStyle(ChatFormatting.GOLD));
                if (oven.getBurnTime() > 0) {
                    tooltip.add(Component.literal("Fuel Remaining: " + (oven.getBurnTime() / 20) + "s").withStyle(ChatFormatting.YELLOW));
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return AUTOMATION_INFO;
        }
    }
}
