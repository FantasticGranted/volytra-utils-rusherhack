package com.volytrautils.rusher;

import com.volytrautils.rusher.modules.combat.Lance;
import com.volytrautils.rusher.modules.combat.MaceSmash;
import com.volytrautils.rusher.modules.movement.elytramotion.ElytraFollow;
import com.volytrautils.rusher.util.BlockBreaker;
import org.rusherhack.client.api.RusherHackAPI;
import org.rusherhack.client.api.feature.module.ModuleCategory;
import org.rusherhack.client.api.plugin.Plugin;
import org.rusherhack.core.event.type.Event;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * RusherHack core plugin entry point for Volytra Utils.
 * Port of Volytra Utils (FantasticGranted), itself derived from quiettee-utils (Quiettee / FragmentZero6b6t, GPL-3.0).
 */
public class VolytraUtilsPlugin extends Plugin {
    public static final String PLUGIN_ID = "volytra-utils-rusherhack";
    public static ModuleCategory CATEGORY;

    private static final Set<Object> SENT = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    @Override
    public void onLoad() {
        this.getLogger().info("Loading Volytra Utils for RusherHack");
        CATEGORY = ModuleCategory.getOrRegister("Volytra Utils");

        RusherHackAPI.getEventBus().subscribe(new BlockBreaker());

        RusherHackAPI.getModuleManager().registerFeature(new MaceSmash());
        RusherHackAPI.getModuleManager().registerFeature(new Lance());
        RusherHackAPI.getModuleManager().registerFeature(new ElytraFollow());
    }

    @Override
    public void onUnload() {
        this.getLogger().info("Volytra Utils unloaded");
    }

    /** Posts a local event on the RusherHack event bus. */
    public static void post(Event event) {
        RusherHackAPI.getEventBus().post(event);
    }

    public static void markSent(Object packet) { SENT.add(packet); }

    public static boolean consumeSent(Object packet) { return SENT.remove(packet); }
}
