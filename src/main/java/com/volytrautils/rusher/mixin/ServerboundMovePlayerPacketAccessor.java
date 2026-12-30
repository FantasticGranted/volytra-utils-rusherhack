package com.volytrautils.rusher.mixin;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerboundMovePlayerPacket.class)
public interface ServerboundMovePlayerPacketAccessor {
    @Mutable @Accessor("x") void volytraUtils$setX(double x);
    @Mutable @Accessor("y") void volytraUtils$setY(double y);
    @Mutable @Accessor("z") void volytraUtils$setZ(double z);
    @Mutable @Accessor("yRot") void volytraUtils$setYaw(float yaw);
    @Mutable @Accessor("xRot") void volytraUtils$setPitch(float pitch);
    @Mutable @Accessor("onGround") void volytraUtils$setOnGround(boolean onGround);
    @Mutable @Accessor("horizontalCollision") void volytraUtils$setHorizontalCollision(boolean horizontalCollision);
}
