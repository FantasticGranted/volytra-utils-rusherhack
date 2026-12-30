package com.volytrautils.rusher.events;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.phys.Vec3;
import org.rusherhack.core.event.type.EventCancellable;

/** Local events that mirror the Meteor events the original modules listen to. */
public final class Events {
    private Events() {}

    public static final class TickPre extends org.rusherhack.core.event.type.Event {}
    public static final class TickPost extends org.rusherhack.core.event.type.Event {}

    /** Mirrors Meteor PlayerMoveEvent: posted at the head of Entity#move for the local player. */
    public static final class PlayerMove extends org.rusherhack.core.event.type.Event {
        public Vec3 movement;
        public PlayerMove(Vec3 movement) { this.movement = movement; }
    }

    /** Mirrors Meteor SendMovementPacketsEvent.Pre (head of LocalPlayer#sendPosition). */
    public static final class SendMovementPre extends org.rusherhack.core.event.type.Event {}
    /** Mirrors Meteor SendMovementPacketsEvent.Post (tail of LocalPlayer#sendPosition). */
    public static final class SendMovementPost extends org.rusherhack.core.event.type.Event {}

    public static final class PacketSend extends EventCancellable {
        public final Packet<?> packet;
        public final Connection connection;
        public PacketSend(Packet<?> packet, Connection connection) { this.packet = packet; this.connection = connection; }
    }

    /** Mirrors Meteor PacketEvent.Sent: posted after Connection#send returns for a packet that was not cancelled. */
    public static final class PacketSent extends org.rusherhack.core.event.type.Event {
        public final Packet<?> packet;
        public final Connection connection;
        public PacketSent(Packet<?> packet, Connection connection) { this.packet = packet; this.connection = connection; }
    }

    public static final class PacketReceive extends EventCancellable {
        public final Packet<?> packet;
        public final Connection connection;
        public PacketReceive(Packet<?> packet, Connection connection) { this.packet = packet; this.connection = connection; }
    }

    public static final class GameLeft extends org.rusherhack.core.event.type.Event {}

    public abstract static class PlayerPositionLook extends org.rusherhack.core.event.type.Event {
        public final net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket packet;
        protected PlayerPositionLook(net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket packet) { this.packet = packet; }
        public static final class Before extends PlayerPositionLook {
            public Before(net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket packet) { super(packet); }
        }
        public static final class After extends PlayerPositionLook {
            public After(net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket packet) { super(packet); }
        }
    }
}
