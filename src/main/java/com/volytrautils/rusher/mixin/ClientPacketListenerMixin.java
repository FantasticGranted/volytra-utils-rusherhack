package com.volytrautils.rusher.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.volytrautils.rusher.VolytraUtilsPlugin;
import com.volytrautils.rusher.events.Events;
import com.volytrautils.rusher.modules.combat.MaceSmash;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Port of the original ClientPlayNetworkHandlerMixin: before/after server position corrections, keep-look restore. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V", shift = At.Shift.AFTER))
    private void volytraUtils$onPlayerPositionHead(ClientboundPlayerPositionPacket packet, CallbackInfo ci,
          @Share("vuYaw") LocalFloatRef yawRef,
          @Share("vuPitch") LocalFloatRef pitchRef,
          @Share("vuKeepLook") LocalBooleanRef keepLookRef,
          @Share("vuTrack") LocalBooleanRef trackRef,
          @Share("vuPlayer") LocalRef<Entity> playerRef,
          @Share("vuWorld") LocalRef<ClientLevel> worldRef) {
        Minecraft client = Minecraft.getInstance();
        trackRef.set((Object) this == client.getConnection());
        if (!trackRef.get()) return;
        playerRef.set(client.player);
        worldRef.set(client.level);
        VolytraUtilsPlugin.post(new Events.PlayerPositionLook.Before(packet));
        keepLookRef.set(client.player != null && MaceSmash.keepLookArmed());
        if (!keepLookRef.get()) return;

        yawRef.set(client.player.getYRot());
        pitchRef.set(client.player.getXRot());
    }

    // Meteor also posts GameLeftEvent when a (new) world is joined while one was loaded, and on reconfiguration.
    @Inject(method = "handleLogin", at = @At("HEAD"))
    private void volytraUtils$onGameJoinHead(net.minecraft.network.protocol.game.ClientboundLoginPacket packet, CallbackInfo ci,
                                            @Share("vuWorldNotNull") LocalBooleanRef worldNotNull) {
        worldNotNull.set(Minecraft.getInstance().level != null);
    }

    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void volytraUtils$onGameJoinTail(net.minecraft.network.protocol.game.ClientboundLoginPacket packet, CallbackInfo ci,
                                            @Share("vuWorldNotNull") LocalBooleanRef worldNotNull) {
        if (worldNotNull.get()) VolytraUtilsPlugin.post(new Events.GameLeft());
    }

    @Inject(method = "handleConfigurationStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V", shift = At.Shift.AFTER))
    private void volytraUtils$onEnterReconfiguration(net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket packet, CallbackInfo ci) {
        VolytraUtilsPlugin.post(new Events.GameLeft());
    }

    @Inject(method = "handleMovePlayer", at = @At("RETURN"))
    private void volytraUtils$onPlayerPositionReturn(ClientboundPlayerPositionPacket packet, CallbackInfo ci,
        @Share("vuYaw") LocalFloatRef yawRef,
        @Share("vuPitch") LocalFloatRef pitchRef,
        @Share("vuKeepLook") LocalBooleanRef keepLookRef,
        @Share("vuTrack") LocalBooleanRef trackRef,
        @Share("vuPlayer") LocalRef<Entity> playerRef,
        @Share("vuWorld") LocalRef<ClientLevel> worldRef) {
        if (!trackRef.get()) return;
        Minecraft client = Minecraft.getInstance();
        MaceSmash.consumeKeepLook();
        if (keepLookRef.get() && client.player != null && client.player == playerRef.get()
            && client.level == worldRef.get() && (Object) this == client.getConnection()) {
            float savedYaw = yawRef.get();
            float savedPitch = pitchRef.get();

            client.player.setYRot(savedYaw + 0.000001f);
            client.player.setXRot(savedPitch + 0.000001f);
            client.player.yHeadRot = savedYaw;
            client.player.yBodyRot = savedYaw;
        }
        VolytraUtilsPlugin.post(new Events.PlayerPositionLook.After(packet));
    }
}
