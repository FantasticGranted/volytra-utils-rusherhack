package com.volytrautils.rusher.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.rusherhack.client.api.accessors.client.IMixinMultiPlayerGameMode;

/** Port of the Meteor InvUtils / FindItemResult helpers used by Volytra Utils (Meteor Development, GPL-3.0). */
public final class Inv {
    private static final Minecraft mc = Minecraft.getInstance();
    public static final int OFFHAND = 45;
    public static int previousSlot = -1;

    private Inv() {}

    public record FindItemResult(int slot, int count) {
        public boolean found() { return slot != -1; }
        public InteractionHand getHand() {
            if (slot == OFFHAND) return InteractionHand.OFF_HAND;
            if (slot == mc.player.getInventory().getSelectedSlot()) return InteractionHand.MAIN_HAND;
            return null;
        }
        public boolean isMainHand() { return getHand() == InteractionHand.MAIN_HAND; }
        public boolean isOffhand() { return getHand() == InteractionHand.OFF_HAND; }
        public boolean isHotbar() { return slot >= 0 && slot <= 8; }
    }

    private static boolean testInMainHand(Item item) { return mc.player.getMainHandItem().getItem() == item; }
    private static boolean testInOffHand(Item item) { return mc.player.getOffhandItem().getItem() == item; }

    public static FindItemResult findInHotbar(Item item) {
        if (testInOffHand(item)) return new FindItemResult(OFFHAND, mc.player.getOffhandItem().getCount());
        if (testInMainHand(item)) return new FindItemResult(mc.player.getInventory().getSelectedSlot(), mc.player.getMainHandItem().getCount());
        int slot = -1, count = 0;
        for (int i = 0; i <= 8; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack.getItem() == item) {
                if (slot == -1) slot = i;
                count += stack.getCount();
            }
        }
        return new FindItemResult(slot, count);
    }

    private static void syncSelected() {
        if (mc.gameMode != null) ((IMixinMultiPlayerGameMode) mc.gameMode).invokeEnsureHasSentCarriedItem();
    }

    public static boolean swap(int slot, boolean swapBack) {
        if (slot == OFFHAND) return true;
        if (slot < 0 || slot > 8) return false;
        if (swapBack && previousSlot == -1) previousSlot = mc.player.getInventory().getSelectedSlot();
        else if (!swapBack) previousSlot = -1;

        mc.player.getInventory().setSelectedSlot(slot);
        syncSelected();
        return true;
    }

    public static boolean swapBack() {
        if (previousSlot == -1) return false;
        boolean r = swap(previousSlot, false);
        previousSlot = -1;
        return r;
    }
}
