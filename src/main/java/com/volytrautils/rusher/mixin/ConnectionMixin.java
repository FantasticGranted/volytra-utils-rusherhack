package com.volytrautils.rusher.mixin;

import com.volytrautils.rusher.VolytraUtilsPlugin;
import com.volytrautils.rusher.events.Events;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mirrors Meteor packet send/sent/receive events. */
@Mixin(Connection.class)
public abstract class ConnectionMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"), cancellable = true)
    private void volytraUtils$onSend(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        Events.PacketSend event = new Events.PacketSend(packet, (Connection) (Object) this);
        VolytraUtilsPlugin.post(event);
        if (event.isCancelled()) {
            ci.cancel();
            return;
        }
        VolytraUtilsPlugin.markSent(packet);
    }

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("RETURN"))
    private void volytraUtils$onSent(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        if (VolytraUtilsPlugin.consumeSent(packet)) {
            VolytraUtilsPlugin.post(new Events.PacketSent(packet, (Connection) (Object) this));
        }
    }

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;genericsFtw(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;)V", shift = At.Shift.BEFORE), cancellable = true)
    private void volytraUtils$onReceive(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if (packet instanceof net.minecraft.network.protocol.BundlePacket<?> bundle) {
            for (java.util.Iterator<? extends Packet<?>> it = bundle.subPackets().iterator(); it.hasNext(); ) {
                Events.PacketReceive event = new Events.PacketReceive(it.next(), (Connection) (Object) this);
                VolytraUtilsPlugin.post(event);
                if (event.isCancelled()) it.remove();
            }
        } else {
            Events.PacketReceive event = new Events.PacketReceive(packet, (Connection) (Object) this);
            VolytraUtilsPlugin.post(event);
            if (event.isCancelled()) ci.cancel();
        }
    }
}
