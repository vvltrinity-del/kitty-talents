package com.kittytalents.loader.neoforge.client.event;

import com.kittytalents.loader.bus.api.Event;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

public class ScreenEvent extends Event {
    private final Screen screen;

    public ScreenEvent(Screen screen) {
        this.screen = screen;
    }

    public Screen getScreen() { return screen; }

    public static class Init extends ScreenEvent {
        public Init(Screen screen) { super(screen); }

        /** The screen has its own buttons now. */
        public static class Post extends Init {
            public Post(Screen screen) { super(screen); }

            public void addListener(AbstractWidget widget) { Screens.getButtons(getScreen()).add(widget); }
        }
    }
}
