package com.kittytalents.client.network;

import com.kittytalents.client.twine.ClientTwineState;
import com.kittytalents.client.gui.CatTalentScreen;
import com.kittytalents.client.gui.VariantChartScreen;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Isolated client-side packet and screen handlers.
 * Ensures zero client class loading on dedicated server environments.
 */
public class ClientPacketHandlers {

    public static void handleSyncCatEquipment(int entityId, ItemStack weapon, ItemStack tool,
                                              ItemStack helmet, ItemStack chest, ItemStack legs, ItemStack boots,
                                              ItemStack accessory, ItemStack cosmetic1, ItemStack cosmetic2, ItemStack cosmetic3,
                                              boolean cosmeticsVisible) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Entity entity = mc.level.getEntity(entityId);
            if (entity instanceof TalentedCat cat) {
                cat.setEquippedWeaponClient(weapon);
                cat.setEquippedToolClient(tool);
                cat.setArmorSlotItemClient(1, helmet);
                cat.setArmorSlotItemClient(2, chest);
                cat.setArmorSlotItemClient(3, legs);
                cat.setArmorSlotItemClient(4, boots);
                cat.setEquippedAccessoryClient(accessory);
                cat.setCosmeticSlotClient(0, cosmetic1);
                cat.setCosmeticSlotClient(1, cosmetic2);
                cat.setCosmeticSlotClient(2, cosmetic3);
                cat.setCosmeticsVisible(cosmeticsVisible);

                if (mc.gui.screen() instanceof CatTalentScreen screen && screen.getMenu().getCat() == cat) {
                    screen.refreshEquipmentUi();
                }
            }
        }
    }

    public static void handleSyncCatEquipment(int entityId, ItemStack weapon, ItemStack tool,
                                              ItemStack helmet, ItemStack chest, ItemStack legs, ItemStack boots,
                                              ItemStack accessory, List<ItemStack> cosmetics) {
        ItemStack c0 = (cosmetics != null && cosmetics.size() > 0) ? cosmetics.get(0) : ItemStack.EMPTY;
        ItemStack c1 = (cosmetics != null && cosmetics.size() > 1) ? cosmetics.get(1) : ItemStack.EMPTY;
        ItemStack c2 = (cosmetics != null && cosmetics.size() > 2) ? cosmetics.get(2) : ItemStack.EMPTY;
        handleSyncCatEquipment(entityId, weapon, tool, helmet, chest, legs, boots, accessory, c0, c1, c2, true);
    }

    public static void handleSyncTalents(int entityId, int skillPoints, Map<String, Integer> talentMap) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            Entity entity = mc.level.getEntity(entityId);
            if (entity instanceof TalentedCat cat) {
                cat.setSkillPoints(skillPoints);
                cat.setAllTalentLevels(talentMap);
                cat.updateAttributes();
                if (mc.gui.screen() instanceof CatTalentScreen screen && screen.getMenu().getCat() == cat) {
                    screen.refreshTalentUi();
                }
            }
        }
    }

    public static void handleSyncTrustedPlayers(int entityId, Map<UUID, String> players, Map<UUID, com.kittytalents.core.perm.TrustRole> roles) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(entityId);
        if (e instanceof TalentedCat cat) {
            cat.setTrustedPlayers(players);
            roles.forEach(cat::setTrustRole);
            if (mc.gui.screen() instanceof CatTalentScreen screen && screen.getMenu().getCat() == cat) {
                screen.refreshTrustUi();
            }
        }
    }

    public static void handleSyncLoadout(int entityId, com.kittytalents.core.component.CatLoadout loadout) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(entityId);
        if (e instanceof TalentedCat cat) {
            loadout.applyTo(cat);
            if (mc.gui.screen() instanceof CatTalentScreen screen && screen.getMenu().getCat() == cat) {
                screen.refreshCombatUi();
            }
        }
    }

    public static void handleSyncCooldowns(int entityId, net.minecraft.nbt.CompoundTag casts) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && casts != null && mc.level.getEntity(entityId) instanceof TalentedCat cat) cat.combat().readCooldowns(casts);
    }

    public static void handleSyncTwine(int catEntityId, boolean twined) {
        ClientTwineState.handleSync(catEntityId, twined);
    }

    public static void handleTwinePosition(int catEntityId, net.minecraft.world.phys.Vec3 position) {
        ClientTwineState.handlePosition(catEntityId, position);
    }

    public static void openVariantChartScreen() {
        Minecraft.getInstance().gui.setScreen(new VariantChartScreen());
    }

    public static void openFieldGuideScreen() {
        Minecraft.getInstance().gui.setScreen(new com.kittytalents.client.gui.FieldGuideScreen());
    }
    public static void handleOpenProducerStickScreen(java.util.List<com.kittytalents.network.PacketSyncConductList.ConductCatDto> cats, boolean defaultToBed) {
        net.minecraft.client.Minecraft.getInstance().gui.setScreen(new com.kittytalents.client.gui.ProducerStickScreen(cats, defaultToBed));
    }
    public static void handleSyncCatStats(int entityId, net.minecraft.nbt.CompoundTag tag) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(entityId);
        if (e instanceof TalentedCat cat) {
            cat.stats().load(tag);
        }
    }
}
