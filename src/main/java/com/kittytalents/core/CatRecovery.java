package com.kittytalents.core;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Keeps the Cat Directory's snapshots in step with the world (6.1).
 * <ul>
 *   <li>A cat that loads with an older generation than its directory entry is a copy from before a rebuild: it is
 *   refused on join, so a rebuilt cat is never duplicated, its gear and inventories included.</li>
 *   <li>Every level save ends by scheduling a directory save if entity saves refreshed any snapshot.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = KittyTalents.MODID)
public final class CatRecovery {
    private CatRecovery() {}

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof TalentedCat cat)) return false;
        CatDirectory dir = CatDirectory.get(level);
        if (dir.isStale(cat)) {
            CatDirectory.Entry e = dir.getEntry(cat.getUUID());
            KittyTalents.LOGGER.info("[Cat Directory] Discarded a stale copy of {} ({}) in {}: generation {} < {} (the cat was rebuilt)",
                    cat.getName().getString(), cat.getUUID(), level.dimension().identifier(), cat.getGeneration(), e == null ? 0 : e.generation);
            return true;
        }
        if (cat.getOwnerUUID() != null) dir.updateLocation(cat);
        return false;
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        ServerLevel overworld = level.getServer().overworld();
        if (CatDirectory.get(level).isDirty()) overworld.getDataStorage().scheduleSave();
    }
}
