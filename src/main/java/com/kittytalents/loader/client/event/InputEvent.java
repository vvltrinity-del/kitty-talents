package com.kittytalents.loader.client.event;

import com.kittytalents.loader.eventbus.api.Event;

public abstract class InputEvent extends Event {
    /** The attack, use or pick-block key. */
    public static class InteractionKeyMappingTriggered extends InputEvent {
        private final boolean attack;
        private boolean swingHand;

        public InteractionKeyMappingTriggered(boolean attack, boolean swingHand) {
            this.attack = attack;
            this.swingHand = swingHand;
        }

        public boolean isAttack() { return attack; }

        public boolean getSwingHand() { return swingHand; }

        public void setSwingHand(boolean swingHand) { this.swingHand = swingHand; }
    }
}
