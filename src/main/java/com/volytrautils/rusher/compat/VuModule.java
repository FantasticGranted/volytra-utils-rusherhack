package com.volytrautils.rusher.compat;

import net.minecraft.client.Minecraft;
import org.rusherhack.client.api.feature.module.ModuleCategory;
import org.rusherhack.client.api.feature.module.ToggleableModule;
import org.rusherhack.client.api.utils.ChatUtils;

/** Toggleable RusherHack module with the Meteor Module conveniences the original code uses. */
public abstract class VuModule extends ToggleableModule {
    public static final Minecraft mc = Minecraft.getInstance();
    protected final Settings.SettingsHolder settings = new Settings.SettingsHolder();

    protected VuModule(ModuleCategory category, String name, String description) {
        super(name, description, category);
    }

    /** Registers the declared settings. Call at the end of the subclass constructor. */
    protected void finishSettings() {
        for (org.rusherhack.core.setting.Setting<?> s : settings.build()) this.registerSettings(s);
    }

    public boolean isActive() { return this.isToggled(); }

    public void onActivate() {}
    public void onDeactivate() {}

    @Override
    public final void onEnable() { onActivate(); }

    @Override
    public final void onDisable() { onDeactivate(); }

    public void info(String message, Object... args) {
        chat(args.length == 0 ? message : String.format(message, args));
    }

    public void warning(String message, Object... args) {
        chat(args.length == 0 ? message : String.format(message, args));
    }

    public void error(String message, Object... args) {
        chat(args.length == 0 ? message : String.format(message, args));
    }

    private void chat(String message) {
        if (mc.level != null) ChatUtils.print("[" + getName() + "] " + message);
    }

    public String getInfoString() { return null; }

    @Override
    public String getMetadata() {
        String s = getInfoString();
        return s == null ? "" : s;
    }
}
