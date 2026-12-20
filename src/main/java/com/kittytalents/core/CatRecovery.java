package com.kittytalents.core;

import com.kittytalents.KittyTalents;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.platform.event.EntityJoinLevelEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * Keeps the Cat Directory's snapshots in step with the world (6.1).
 * <ul>
 *   <li>A cat that loads with an older generation than its directory entry is a copy from before a rebuild: it is
 *   discarded on load, so a rebuilt cat is never duplicated, its gear and inventories included.</li>
 *   <li>Before/after server saves, schedules a directory save if entity saves refreshed any snapshot.</li>
 * </ul>
 */
public final class CatRecovery {
    private CatRecovery() {}

    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof TalentedCat cat)) return;
        CatDirectory dir = CatDirectory.get(level);
        if (dir.isStale(cat)) {
            CatDirectory.Entry e = dir.getEntry(cat.getUUID());
            KittyTalents.LOGGER.info("[Cat Directory] Discarded a stale copy of {} ({}) in {}: generation {} < {} (the cat was rebuilt)",
                    cat.getName().getString(), cat.getUUID(), level.dimension().identifier(), cat.getGeneration(), e == null ? 0 : e.generation);
            cat.discard();
            return;
        }
        if (cat.getOwnerUUID() != null) dir.updateLocation(cat);
    }

    public static void onServerSave(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (CatDirectory.get(overworld).isDirty()) overworld.getDataStorage().scheduleSave();
    }
}
