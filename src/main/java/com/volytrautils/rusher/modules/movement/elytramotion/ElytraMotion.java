package com.volytrautils.rusher.modules.movement.elytramotion;

import com.volytrautils.rusher.VolytraUtilsPlugin;

import com.volytrautils.rusher.compat.Settings.*;
import com.volytrautils.rusher.compat.Settings.Setting;
import com.volytrautils.rusher.compat.*;
import com.volytrautils.rusher.events.Events;
import com.volytrautils.rusher.mixin.*;
import org.rusherhack.core.event.subscribe.Subscribe;
import org.rusherhack.core.event.stage.Stage;
import static com.volytrautils.rusher.compat.VuModule.mc;

import com.volytrautils.rusher.util.AccelFlight;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

public abstract class ElytraMotion extends VuModule {
    protected final SettingGroup sgEnvelope = settings.createGroup("Speed Envelope");

    public final Setting<Double> maxHorizontal = sgEnvelope.add(new DoubleSetting.Builder()
        .name("max-horizontal-speed")
        .description("Horizontal speed cap in blocks per tick.")
        .defaultValue(3.0)
        .min(0.1)
        .sliderRange(0.1, 6)
        .build()
    );

    public final Setting<Double> maxVertical = sgEnvelope.add(new DoubleSetting.Builder()
        .name("max-vertical-speed")
        .description("Vertical speed cap in blocks per tick.")
        .defaultValue(1.5)
        .min(0.1)
        .sliderRange(0.1, 4)
        .build()
    );

    public final Setting<Boolean> autoTakeoff = sgEnvelope.add(new BoolSetting.Builder()
        .name("auto-takeoff")
        .description("Jump and open the elytra automatically.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> chunkGuard = sgEnvelope.add(new BoolSetting.Builder()
        .name("chunk-guard")
        .description("Never fly into unloaded chunks.")
        .defaultValue(true)
        .build()
    );

    protected final SettingGroup sgAccel = settings.createGroup("Volytra Accel");

    public final Setting<Boolean> useAccel = sgAccel.add(new BoolSetting.Builder()
        .name("accel-flight")
        .description("Use VolytraFly-style acceleration ramping instead of jumping to max speed.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Double> accelStart = sgAccel.add(new DoubleSetting.Builder()
        .name("accel-start-speed")
        .description("Horizontal speed at the start of the ramp (blocks/tick).")
        .defaultValue(1.0)
        .min(0)
        .sliderRange(0, 6)
        .visible(useAccel::get)
        .build()
    );

    public final Setting<Double> accelPlateau = sgAccel.add(new DoubleSetting.Builder()
        .name("accel-plateau")
        .description("Speed where the ramp gain tends toward zero.")
        .defaultValue(3.0)
        .min(0.01)
        .sliderRange(0.5, 15)
        .visible(useAccel::get)
        .build()
    );

    public final Setting<Double> accelStep = sgAccel.add(new DoubleSetting.Builder()
        .name("accel-step")
        .description("How fast horizontal speed ramps up each tick.")
        .defaultValue(0.3)
        .min(0.01)
        .max(5)
        .sliderRange(0.01, 2)
        .visible(useAccel::get)
        .build()
    );

    public final Setting<Boolean> accelUpward = sgAccel.add(new BoolSetting.Builder()
        .name("accel-upward")
        .description("Also accelerate upward (VolytraFly accelerate-upward).")
        .defaultValue(false)
        .visible(useAccel::get)
        .build()
    );

    public final Setting<Double> accelVerticalStart = sgAccel.add(new DoubleSetting.Builder()
        .name("accel-vertical-start")
        .description("Vertical start speed for the ramp.")
        .defaultValue(0.5)
        .min(0)
        .sliderRange(0, 6)
        .visible(() -> useAccel.get() && accelUpward.get())
        .build()
    );

    public final Setting<Double> accelVerticalPlateau = sgAccel.add(new DoubleSetting.Builder()
        .name("accel-vertical-plateau")
        .description("Vertical plateau for the ramp.")
        .defaultValue(1.5)
        .min(0.01)
        .sliderRange(0.5, 8)
        .visible(() -> useAccel.get() && accelUpward.get())
        .build()
    );

    public final Setting<Double> accelVerticalStep = sgAccel.add(new DoubleSetting.Builder()
        .name("accel-vertical-step")
        .description("How fast vertical speed ramps up.")
        .defaultValue(0.3)
        .min(0.01)
        .max(5)
        .sliderRange(0.01, 2)
        .visible(() -> useAccel.get() && accelUpward.get())
        .build()
    );

    protected final AccelFlight accel = new AccelFlight();

    protected Vec3 desired = new Vec3(0, 0, 0);
    protected boolean hasDesired;
    protected boolean additive;

    protected static ElytraMotion priorityOwner;

    protected double maxDownOverride = -1;

    private int takeoffTimer;

    protected AccelFlight.Config accelConfig() {
        return new AccelFlight.Config(
            accelStart.get(),
            maxHorizontal.get(),
            accelPlateau.get(),
            accelStep.get(),
            accelVerticalStart.get(),
            maxVertical.get(),
            accelVerticalPlateau.get(),
            accelVerticalStep.get(),
            accelUpward.get()
        );
    }

    public ElytraMotion(String name, String description) {
        super(VolytraUtilsPlugin.CATEGORY, "volytra-utils-" + name, description);
    }

    @Override
    public void onActivate() {
        hasDesired = false;
        additive = false;
        takeoffTimer = 0;
        accel.reset(accelConfig());
        onStart();
    }


    @Override
    public void onDeactivate() {
        hasDesired = false;
        maxDownOverride = -1;
        if (priorityOwner == this) priorityOwner = null;
        onStop();
    }

    protected void onStart() {
    }

    protected void onStop() {
    }

    protected abstract void fly();

    @Subscribe(priority = 0)
    private void onTick(Events.TickPre event) {
        if (mc.player == null || mc.level == null) return;

        hasDesired = false;
        additive = false;

        if (!mc.player.isFallFlying()) {
            if (autoTakeoff.get()) handleTakeoff();
        }

        fly();
    }

    @Subscribe(priority = -200)
    private void onPlayerMove(Events.PlayerMove event) {
        if (!hasDesired || !mc.player.isFallFlying()) return;
        if (priorityOwner != null && priorityOwner != this && priorityOwner.isActive()) return;

        double vx = desired.x, vy = desired.y, vz = desired.z;
        if (additive) {
            vx += event.movement.x;
            vy += event.movement.y;
            vz += event.movement.z;
        }

        AccelFlight.Config cfg = accelConfig();
        double h = Math.sqrt(vx * vx + vz * vz);
        boolean movingH = h > 1e-6;
        if (useAccel.get()) {
            accel.tickHorizontal(movingH, cfg);
            if (movingH) {
                double[] scaled = accel.scaleHorizontal(vx, vz);
                vx = scaled[0];
                vz = scaled[1];
            }
            int vSign = vy > 1e-6 ? 1 : (vy < -1e-6 ? -1 : 0);
            accel.tickVertical(vSign, cfg);
            if (vSign != 0 && (vSign < 0 || cfg.accelerateUpward())) {
                vy = accel.capVertical(vy);
            } else {
                double maxV = maxVertical.get();
                double maxDown = maxDownOverride > 0 ? maxDownOverride : maxV;
                if (vy > maxV) vy = maxV;
                if (vy < -maxDown) vy = -maxDown;
            }
        } else {
            double maxH = maxHorizontal.get();
            if (h > maxH) {
                vx = vx / h * maxH;
                vz = vz / h * maxH;
            }
            double maxV = maxVertical.get();
            double maxDown = maxDownOverride > 0 ? maxDownOverride : maxV;
            if (vy > maxV) vy = maxV;
            if (vy < -maxDown) vy = -maxDown;
        }

        if (chunkGuard.get()) {
            int chunkX = (int) Math.floor((mc.player.getX() + vx) / 16);
            int chunkZ = (int) Math.floor((mc.player.getZ() + vz) / 16);
            if (!mc.level.getChunkSource().hasChunk(chunkX, chunkZ)) {
                vx = 0;
                vz = 0;
            }
        }

        event.movement = new Vec3(vx, vy, vz);
    }

    private void handleTakeoff() {
        if (mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() != Items.ELYTRA) return;

        if (mc.player.onGround()) {
            if (takeoffTimer++ % 10 == 0) {
                mc.player.setSprinting(true);
                mc.player.jumpFromGround();
            }
        } else if (mc.player.getDeltaMovement().y < 0) {

            mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
        }
    }

    protected void setDesired(double vx, double vy, double vz) {
        desired = new Vec3(vx, vy, vz);
        hasDesired = true;
        additive = false;
    }

    protected void addDesired(double vx, double vy, double vz) {
        desired = new Vec3(vx, vy, vz);
        hasDesired = true;
        additive = true;
    }

    protected void clearDesired() {
        hasDesired = false;
    }

    protected void steerTo(double x, double y, double z) {
        double dx = x - mc.player.getX();
        double dy = y - mc.player.getY();
        double dz = z - mc.player.getZ();

        double h = Math.sqrt(dx * dx + dz * dz);
        double maxH = maxHorizontal.get();
        double vx = 0, vz = 0;
        if (h > 1e-6) {
            double step = Math.min(h, maxH);
            vx = dx / h * step;
            vz = dz / h * step;
        }

        double maxV = maxVertical.get();
        double vy = Math.max(-maxV, Math.min(maxV, dy));

        setDesired(vx, vy, vz);
    }

    protected boolean blocked(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        ClipContext context = new ClipContext(new Vec3(fromX, fromY, fromZ), new Vec3(toX, toY, toZ), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player);
        return mc.level.clip(context).getType() == HitResult.Type.BLOCK;
    }

    protected boolean spaceFree(double x, double y, double z) {
        net.minecraft.world.phys.AABB box = mc.player.getBoundingBox().move(x - mc.player.getX(), y - mc.player.getY(), z - mc.player.getZ());
        return mc.level.noCollision(mc.player, box);
    }

    protected boolean pathClear(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        double dx = toX - fromX, dy = toY - fromY, dz = toZ - fromZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int samples = Math.max(1, (int) Math.ceil(dist / 0.5));
        for (int i = 1; i <= samples; i++) {
            double t = (double) i / samples;
            if (!spaceFree(fromX + dx * t, fromY + dy * t, fromZ + dz * t)) return false;
        }
        return true;
    }

    protected boolean insideBlock() {
        return !spaceFree(mc.player.getX(), mc.player.getY(), mc.player.getZ());
    }

    protected double heightAboveGround(double maxDepth) {
        ClipContext context = new ClipContext(new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ()), new Vec3(mc.player.getX(), mc.player.getY() - maxDepth, mc.player.getZ()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player);
        var hit = mc.level.clip(context);
        if (hit.getType() != HitResult.Type.BLOCK) return maxDepth;
        return mc.player.getY() - hit.getLocation().y;
    }

    protected void lookAt(double x, double y, double z) {
        Rotations.rotate(Rotations.getYaw(new Vec3(x, y, z)), Rotations.getPitch(new Vec3(x, y, z)));
    }

    protected Player findTarget(String name, double range, Players.SortPriority priority) {
        if (name != null && !name.isBlank()) {
            for (AbstractClientPlayer player : mc.level.players()) {
                if (player == mc.player) continue;
                if (player.getGameProfile().name().equalsIgnoreCase(name.trim())) {
                    return player.isAlive() && mc.player.distanceTo(player) <= range ? player : null;
                }
            }
            return null;
        }

        Player target = Players.getPlayerTarget(range, priority);
        return Players.isBadTarget(target, range) ? null : target;
    }

    protected boolean validTarget(Player target, double range) {
        return target != null && target.isAlive() && !target.isRemoved() && mc.player.distanceTo(target) <= range;
    }
}
