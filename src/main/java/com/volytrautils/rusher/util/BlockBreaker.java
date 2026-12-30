package com.volytrautils.rusher.util;

import com.volytrautils.rusher.compat.Settings.*;
import com.volytrautils.rusher.compat.Settings.Setting;
import com.volytrautils.rusher.compat.*;
import com.volytrautils.rusher.events.Events;
import com.volytrautils.rusher.mixin.*;
import org.rusherhack.core.event.subscribe.Subscribe;
import org.rusherhack.core.event.stage.Stage;
import static com.volytrautils.rusher.compat.VuModule.mc;

import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;


public final class BlockBreaker {
    private static boolean breaking;
    private static boolean breakingThisTick;

    public BlockBreaker() {}

    @Subscribe(priority = 300)
    private void onTickPre(Events.TickPre event) {
        breakingThisTick = false;
    }

    @Subscribe(priority = -300)
    private void onTickPost(Events.TickPost event) {
        if (!breakingThisTick && breaking) {
            breaking = false;
            if (mc.gameMode != null) mc.gameMode.stopDestroyBlock();
        }
    }

    public static boolean breakBlock(BlockPos blockPos, boolean swing) {
        if (!BlockHelper.canBreak(blockPos, mc.level.getBlockState(blockPos))) return false;

        BlockPos pos = blockPos instanceof BlockPos.MutableBlockPos ? new BlockPos(blockPos) : blockPos;

        if (mc.gameMode.isDestroying())
            mc.gameMode.continueDestroyBlock(pos, BlockHelper.getDirection(blockPos));
        else mc.gameMode.startDestroyBlock(pos, BlockHelper.getDirection(blockPos));

        if (swing) mc.player.swing(InteractionHand.MAIN_HAND);
        else mc.getConnection().send(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));

        breaking = true;
        breakingThisTick = true;

        return true;
    }
}
