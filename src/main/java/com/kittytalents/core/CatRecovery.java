package com.kittytalents.core;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import net.minecraft.server.level.ServerLevel;
import com.kittytalents.loader.event.entity.EntityJoinLevelEvent;
import com.kittytalents.loader.event.level.LevelEvent;
import com.kittytalents.loader.eventbus.api.EventPriority;
import com.kittytalents.loader.eventbus.api.SubscribeEvent;
import com.kittytalents.loader.fml.common.Mod;

/**
 * Keeps the Cat Directory's snapshots in step with the world (6.1).
 * <ul>
 *   <li>A cat that loads with an older generation than its directory entry is a copy from before a rebuild: it is
 *   refused on join, so a rebuilt cat is never duplicated, its gear and inventories included.</li>
 *   <li>Every level save ends by writing the directory again if entity saves refreshed any snapshot: the level's own
 *   data is written before its entities, so without this the file on disk would lag one save behind.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = KittyTalents.MODID)
public final class CatRecovery {
    private CatRecovery() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof TalentedCat cat)) return;
        CatDirectory dir = CatDirectory.get(level);
        if (dir.isStale(cat)) {
            event.setCanceled(true);
            CatDirectory.Entry e = dir.getEntry(cat.getUUID());
            KittyTalents.LOGGER.info("[Cat Directory] Discarded a stale copy of {} ({}) in {}: generation {} < {} (the cat was rebuilt)",
                    cat.getName().getString(), cat.getUUID(), level.dimension().location(), cat.getGeneration(), e == null ? 0 : e.generation);
            return;
        }
        if (cat.getOwnerUUID() != null) dir.updateLocation(cat);
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        ServerLevel overworld = level.getServer().overworld();
        if (CatDirectory.get(level).isDirty()) overworld.getDataStorage().save();
    }
}
