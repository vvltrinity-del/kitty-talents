package com.kittytalents.client;

import com.kittytalents.KittyTalents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client half of the mod: the live settings screen behind Mods -> Kitty Talents -> Config. */
@Mod(value = KittyTalents.MODID, dist = Dist.CLIENT)
public final class KittyTalentsClient {
    public KittyTalentsClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mod, parent) -> new com.kittytalents.client.cinematics.KittyTalentsSettingsScreen(parent));
    }
}
