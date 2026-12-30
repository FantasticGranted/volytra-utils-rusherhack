package com.volytrautils.rusher.mixin;

import com.volytrautils.rusher.VolytraUtilsPlugin;
import com.volytrautils.rusher.events.Events;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mirrors Meteor TickEvent.Pre/Post and GameLeftEvent. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow public net.minecraft.client.multiplayer.ClientLevel level;

    @Inject(method = "tick", at = @At("HEAD"))
    private void volytraUtils$preTick(CallbackInfo ci) {
        VolytraUtilsPlugin.post(new Events.TickPre());
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void volytraUtils$postTick(CallbackInfo ci) {
        VolytraUtilsPlugin.post(new Events.TickPost());
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void volytraUtils$onDisconnect(Screen screen, boolean transferring, boolean stopSound, CallbackInfo ci) {
        if (this.level != null) VolytraUtilsPlugin.post(new Events.GameLeft());
    }
}
