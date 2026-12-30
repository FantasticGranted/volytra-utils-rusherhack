package com.volytrautils.rusher.mixin;

import com.volytrautils.rusher.VolytraUtilsPlugin;
import com.volytrautils.rusher.events.Events;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Mirrors Meteor EntityMixin#onMove: lets modules replace the local player's movement vector. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3 volytraUtils$onMove(Vec3 movement, MoverType type) {
        if ((Object) this != Minecraft.getInstance().player) return movement;
        Events.PlayerMove event = new Events.PlayerMove(movement);
        VolytraUtilsPlugin.post(event);
        return event.movement;
    }
}
