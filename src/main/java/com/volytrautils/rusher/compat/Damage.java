package com.volytrautils.rusher.compat;

import com.volytrautils.rusher.util.ExplosionReductions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiFunction;

/** Port of Meteor DamageUtils.crystalDamage(target, targetPos, targetBox, explosionPos, HIT_FACTORY) (Meteor Development, GPL-3.0). */
public final class Damage {
    private static final Minecraft mc = Minecraft.getInstance();
    private Damage() {}

    public record ExposureRaycastContext(Vec3 start, Vec3 end) {}

    @FunctionalInterface
    public interface RaycastFactory extends BiFunction<ExposureRaycastContext, BlockPos, BlockHitResult> {}

    public static final RaycastFactory HIT_FACTORY = (context, blockPos) -> {
        BlockState blockState = mc.level.getBlockState(blockPos);
        if (blockState.getBlock().getExplosionResistance() < 600) return null;
        return blockState.getCollisionShape(mc.level, blockPos).clip(context.start(), context.end(), blockPos);
    };

    public static float crystalDamage(LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, RaycastFactory raycastFactory) {
        return explosionDamage(target, targetPos, targetBox, explosionPos, 12f, raycastFactory);
    }

    public static float explosionDamage(LivingEntity target, Vec3 targetPos, AABB targetBox, Vec3 explosionPos, float power, RaycastFactory raycastFactory) {
        double modDistance = Math.sqrt(distSq(targetPos, explosionPos));
        if (modDistance > power) return 0f;
        double exposure = getExposure(explosionPos, targetBox, raycastFactory);
        double impact = (1 - (modDistance / power)) * exposure;
        float damage = (int) ((impact * impact + impact) / 2 * 7 * 12 + 1);
        return ExplosionReductions.of(target).apply(damage);
    }

    private static double distSq(Vec3 a, Vec3 b) {
        double f = a.x - b.x, g = a.y - b.y, h = a.z - b.z;
        return org.joml.Math.fma(f, f, org.joml.Math.fma(g, g, h * h));
    }

    private static float getExposure(Vec3 source, AABB box, RaycastFactory raycastFactory) {
        double xDiff = box.maxX - box.minX;
        double yDiff = box.maxY - box.minY;
        double zDiff = box.maxZ - box.minZ;

        double xStep = 1 / (xDiff * 2 + 1);
        double yStep = 1 / (yDiff * 2 + 1);
        double zStep = 1 / (zDiff * 2 + 1);

        if (xStep > 0 && yStep > 0 && zStep > 0) {
            int misses = 0;
            int hits = 0;

            double xOffset = (1 - Math.floor(1 / xStep) * xStep) * 0.5;
            double zOffset = (1 - Math.floor(1 / zStep) * zStep) * 0.5;

            xStep = xStep * xDiff;
            yStep = yStep * yDiff;
            zStep = zStep * zDiff;

            double startX = box.minX + xOffset;
            double startY = box.minY;
            double startZ = box.minZ + zOffset;
            double endX = box.maxX + xOffset;
            double endY = box.maxY;
            double endZ = box.maxZ + zOffset;

            for (double x = startX; x <= endX; x += xStep) {
                for (double y = startY; y <= endY; y += yStep) {
                    for (double z = startZ; z <= endZ; z += zStep) {
                        Vec3 position = new Vec3(x, y, z);
                        if (raycast(new ExposureRaycastContext(position, source), raycastFactory) == null) misses++;
                        hits++;
                    }
                }
            }
            return (float) misses / hits;
        }
        return 0f;
    }

    private static BlockHitResult raycast(ExposureRaycastContext context, RaycastFactory raycastFactory) {
        return BlockGetter.traverseBlocks(context.start, context.end, context, raycastFactory, ctx -> null);
    }
}
