package com.volytrautils.rusher.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.rusherhack.client.api.RusherHackAPI;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Port of the Meteor PlayerUtils / EntityUtils / TargetUtils / Friends helpers used by Volytra Utils (Meteor Development, GPL-3.0). */
public final class Players {
    private static final Minecraft mc = Minecraft.getInstance();
    private Players() {}

    public static int getPing() {
        if (mc.getConnection() == null || mc.player == null) return 0;
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        if (info == null) return 0;
        return info.getLatency();
    }

    public static double distanceTo(Entity entity) {
        return distanceTo(entity.getX(), entity.getY(), entity.getZ());
    }

    public static double distanceTo(double x, double y, double z) {
        return Math.sqrt(squaredDistanceTo(x, y, z));
    }

    public static double squaredDistanceTo(Entity entity) {
        return squaredDistanceTo(entity.getX(), entity.getY(), entity.getZ());
    }

    public static double squaredDistanceTo(double x, double y, double z) {
        double f = x - mc.player.getX();
        double g = y - mc.player.getY();
        double h = z - mc.player.getZ();
        return org.joml.Math.fma(f, f, org.joml.Math.fma(g, g, h * h));
    }

    public static boolean isWithin(Entity entity, double r) {
        return squaredDistanceTo(entity) <= r * r;
    }

    public static boolean canSeeEntity(Entity entity) {
        Vec3 vec1 = new Vec3(mc.player.getX(), mc.player.getY() + mc.player.getEyeHeight(), mc.player.getZ());
        Vec3 feet = new Vec3(entity.getX(), entity.getY(), entity.getZ());
        boolean canSeeFeet = mc.level.clip(new ClipContext(vec1, feet, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
        Vec3 eyes = new Vec3(entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ());
        boolean canSeeEyes = mc.level.clip(new ClipContext(vec1, eyes, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
        return canSeeFeet || canSeeEyes;
    }

    public static String getName(Entity entity) {
        if (entity == null) return null;
        if (entity instanceof Player) return entity.getName().getString();
        return entity.getType().getDescription().getString();
    }

    public static GameType getGameMode(Player player) {
        if (player == null || mc.getConnection() == null) return null;
        PlayerInfo info = mc.getConnection().getPlayerInfo(player.getUUID());
        if (info == null) return null;
        return info.getGameMode();
    }

    /** RusherHack friends replace Meteor friends. */
    public static boolean shouldAttack(Player player) {
        return !RusherHackAPI.getRelationManager().isFriend(player.getGameProfile().name());
    }

    public enum SortPriority implements Comparator<Entity> {
        LowestDistance(Comparator.comparingDouble(Players::squaredDistanceTo)),
        HighestDistance((e1, e2) -> Double.compare(Players.squaredDistanceTo(e2), Players.squaredDistanceTo(e1))),
        LowestHealth(SortPriority::sortHealth),
        HighestHealth((e1, e2) -> sortHealth(e2, e1)),
        ClosestAngle(SortPriority::sortAngle);

        private final Comparator<Entity> comparator;
        SortPriority(Comparator<Entity> comparator) { this.comparator = comparator; }
        @Override public int compare(Entity o1, Entity o2) { return comparator.compare(o1, o2); }

        private static int sortHealth(Entity e1, Entity e2) {
            boolean e1l = e1 instanceof net.minecraft.world.entity.LivingEntity;
            boolean e2l = e2 instanceof net.minecraft.world.entity.LivingEntity;
            if (!e1l && !e2l) return 0;
            else if (e1l && !e2l) return 1;
            else if (!e1l) return -1;
            return Float.compare(((net.minecraft.world.entity.LivingEntity) e1).getHealth(), ((net.minecraft.world.entity.LivingEntity) e2).getHealth());
        }

        private static int sortAngle(Entity e1, Entity e2) {
            boolean e1l = e1 instanceof net.minecraft.world.entity.LivingEntity;
            boolean e2l = e2 instanceof net.minecraft.world.entity.LivingEntity;
            if (!e1l && !e2l) return 0;
            else if (e1l && !e2l) return 1;
            else if (!e1l) return -1;
            double e1yaw = Math.abs(Rotations.getYaw(e1) - mc.player.getYRot());
            double e2yaw = Math.abs(Rotations.getYaw(e2) - mc.player.getYRot());
            double e1pitch = Math.abs(Rotations.getPitch(e1) - mc.player.getXRot());
            double e2pitch = Math.abs(Rotations.getPitch(e2) - mc.player.getXRot());
            return Double.compare(e1yaw * e1yaw + e1pitch * e1pitch, e2yaw * e2yaw + e2pitch * e2pitch);
        }
    }

    public static Entity get(Predicate<Entity> isGood, SortPriority sortPriority) {
        List<Entity> list = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity != null && isGood.test(entity)) list.add(entity);
        }
        list.sort(sortPriority);
        return list.isEmpty() ? null : list.get(0);
    }

    public static Player getPlayerTarget(double range, SortPriority priority) {
        if (mc.player == null || mc.level == null) return null;
        return (Player) get(entity -> {
            if (!(entity instanceof Player player) || entity == mc.player) return false;
            if (player.isDeadOrDying() || player.getHealth() <= 0) return false;
            if (!isWithin(entity, range)) return false;
            if (!shouldAttack(player)) return false;
            return getGameMode(player) == GameType.SURVIVAL;
        }, priority);
    }

    public static boolean isBadTarget(Player target, double range) {
        if (target == null) return true;
        return !isWithin(target, range) || !target.isAlive() || target.isDeadOrDying() || target.getHealth() <= 0;
    }
}
