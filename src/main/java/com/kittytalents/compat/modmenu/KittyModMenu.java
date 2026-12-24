package com.kittytalents.compat.modmenu;

import com.kittytalents.client.cinematics.KittyTalentsSettingsScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** The live settings screen behind Mod Menu's Configure button. Only loaded when Mod Menu is installed. */
public final class KittyModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return KittyTalentsSettingsScreen::new;
    }
}
