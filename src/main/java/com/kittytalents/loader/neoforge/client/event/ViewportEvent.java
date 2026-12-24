package com.kittytalents.loader.neoforge.client.event;

import com.kittytalents.loader.bus.api.Event;
import net.minecraft.client.Camera;

public class ViewportEvent extends Event {
    private final Camera camera;
    private final double partialTick;

    public ViewportEvent(Camera camera, double partialTick) {
        this.camera = camera;
        this.partialTick = partialTick;
    }

    public Camera getCamera() { return camera; }

    public double getPartialTick() { return partialTick; }

    public static class ComputeFov extends ViewportEvent {
        private double FOV;

        public ComputeFov(Camera camera, double partialTick, double FOV) {
            super(camera, partialTick);
            this.FOV = FOV;
        }

        public double getFOV() { return FOV; }

        public void setFOV(double FOV) { this.FOV = FOV; }
    }

    public static class ComputeCameraAngles extends ViewportEvent {
        private float yaw;
        private float pitch;
        private float roll;

        public ComputeCameraAngles(Camera camera, double partialTick, float yaw, float pitch, float roll) {
            super(camera, partialTick);
            this.yaw = yaw;
            this.pitch = pitch;
            this.roll = roll;
        }

        public float getYaw() { return yaw; }

        public void setYaw(float yaw) { this.yaw = yaw; }

        public float getPitch() { return pitch; }

        public void setPitch(float pitch) { this.pitch = pitch; }

        public float getRoll() { return roll; }

        public void setRoll(float roll) { this.roll = roll; }
    }
}
