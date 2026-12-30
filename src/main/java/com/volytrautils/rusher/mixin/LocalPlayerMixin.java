package com.volytrautils.rusher.mixin;

import com.volytrautils.rusher.VolytraUtilsPlugin;
import com.volytrautils.rusher.compat.Rotations;
import com.volytrautils.rusher.events.Events;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mirrors Meteor ClientPlayerEntityMixin sendMovementPackets pre/post, and applies queued rotations around it. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void volytraUtils$sendPositionHead(CallbackInfo ci) {
        VolytraUtilsPlugin.post(new Events.SendMovementPre());
        Rotations.onSendMovementPacketsPre();
    }

    @Inject(method = "sendPosition", at = @At("TAIL"))
    private void volytraUtils$sendPositionTail(CallbackInfo ci) {
        Rotations.onSendMovementPacketsPost();
        VolytraUtilsPlugin.post(new Events.SendMovementPost());
    }
}
