package com.volytrautils.rusher.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of Meteor Client's Rotations (Meteor Development, GPL-3.0) behaviour used by Volytra Utils:
 * a rotation requested during the tick is applied to the player while the movement packet is built,
 * then the client's own look is restored, and it is held for rotationHoldTicks (Meteor default 4).
 */
public final class Rotations {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final int ROTATION_HOLD_TICKS = 4;

    public static float serverYaw;
    public static float serverPitch;

    private static final List<Rotation> rotations = new ArrayList<>();
    private static float preYaw, prePitch;
    private static Rotation lastRotation;
    private static int lastRotationTimer;
    private static boolean sentLastRotation;
    private static int i = 0;

    private Rotations() {}

    private static final class Rotation {
        double yaw, pitch;
        int priority;
        Runnable callback;
        void set(double yaw, double pitch, int priority, Runnable callback) {
            this.yaw = yaw; this.pitch = pitch; this.priority = priority; this.callback = callback;
        }
        void sendPacket() {
            mc.getConnection().send(new ServerboundMovePlayerPacket.Rot((float) yaw, (float) pitch, mc.player.onGround(), mc.player.horizontalCollision));
            runCallback();
        }
        void runCallback() { if (callback != null) callback.run(); }
    }

    private static final List<Rotation> pool = new ArrayList<>();
    private static Rotation obtain() { return pool.isEmpty() ? new Rotation() : pool.remove(pool.size() - 1); }

    public static void rotate(double yaw, double pitch, int priority, Runnable callback) {
        Rotation rotation = obtain();
        rotation.set(yaw, pitch, priority, callback);
        int idx = 0;
        for (; idx < rotations.size(); idx++) {
            if (priority > rotations.get(idx).priority) break;
        }
        rotations.add(idx, rotation);
    }

    public static void rotate(double yaw, double pitch, int priority) { rotate(yaw, pitch, priority, null); }
    public static void rotate(double yaw, double pitch) { rotate(yaw, pitch, 0, null); }

    private static void resetLastRotation() {
        if (lastRotation != null) {
            pool.add(lastRotation);
            lastRotation = null;
            lastRotationTimer = 0;
        }
    }

    public static void onSendMovementPacketsPre() {
        if (mc.player == null || mc.getCameraEntity() != mc.player) return;
        sentLastRotation = false;
        if (!rotations.isEmpty()) {
            resetLastRotation();
            Rotation rotation = rotations.get(i);
            setupMovementPacketRotation(rotation);
            if (rotations.size() > 1) pool.add(rotation);
            i++;
        } else if (lastRotation != null) {
            if (lastRotationTimer >= ROTATION_HOLD_TICKS) {
                resetLastRotation();
            } else {
                setupMovementPacketRotation(lastRotation);
                sentLastRotation = true;
                lastRotationTimer++;
            }
        }
    }

    private static void setupMovementPacketRotation(Rotation rotation) {
        preYaw = mc.player.getYRot();
        prePitch = mc.player.getXRot();
        mc.player.setYRot((float) rotation.yaw);
        mc.player.setXRot((float) rotation.pitch);
        setCamRotation(rotation.yaw, rotation.pitch);
    }

    public static void onSendMovementPacketsPost() {
        if (mc.player == null) { rotations.clear(); i = 0; return; }
        if (!rotations.isEmpty()) {
            if (mc.getCameraEntity() == mc.player) {
                rotations.get(i - 1).runCallback();
                if (rotations.size() == 1) lastRotation = rotations.get(i - 1);
                resetPreRotation();
            }
            for (; i < rotations.size(); i++) {
                Rotation rotation = rotations.get(i);
                setCamRotation(rotation.yaw, rotation.pitch);
                rotation.sendPacket();
                if (i == rotations.size() - 1) lastRotation = rotation;
                else pool.add(rotation);
            }
            rotations.clear();
            i = 0;
        } else if (sentLastRotation) {
            resetPreRotation();
        }
    }

    private static void resetPreRotation() {
        mc.player.setYRot(preYaw);
        mc.player.setXRot(prePitch);
    }

    public static void setCamRotation(double yaw, double pitch) {
        serverYaw = (float) yaw;
        serverPitch = (float) pitch;
    }

    /** Called when the server reports the player's rotation (position look packet). */
    public static void onServerRotation(float yaw, float pitch) {
        serverYaw = yaw;
        serverPitch = pitch;
    }

    public static double getYaw(Entity entity) {
        return mc.player.getYRot() + Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(entity.getZ() - mc.player.getZ(), entity.getX() - mc.player.getX())) - 90f - mc.player.getYRot());
    }

    public static double getYaw(Vec3 pos) {
        return mc.player.getYRot() + Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(pos.z() - mc.player.getZ(), pos.x() - mc.player.getX())) - 90f - mc.player.getYRot());
    }

    public static double getPitch(Vec3 pos) {
        double diffX = pos.x() - mc.player.getX();
        double diffY = pos.y() - (mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()));
        double diffZ = pos.z() - mc.player.getZ();
        double diffXZ = Math.sqrt(diffX * diffX + diffZ * diffZ);
        return mc.player.getXRot() + Mth.wrapDegrees((float) -Math.toDegrees(Math.atan2(diffY, diffXZ)) - mc.player.getXRot());
    }

    public static double getPitch(Entity entity) {
        double y = entity.getY() + entity.getBbHeight() / 2;
        double diffX = entity.getX() - mc.player.getX();
        double diffY = y - (mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()));
        double diffZ = entity.getZ() - mc.player.getZ();
        double diffXZ = Math.sqrt(diffX * diffX + diffZ * diffZ);
        return mc.player.getXRot() + Mth.wrapDegrees((float) -Math.toDegrees(Math.atan2(diffY, diffXZ)) - mc.player.getXRot());
    }
}
