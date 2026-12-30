package com.volytrautils.rusher.compat;

import net.minecraft.world.entity.EntityType;
import org.rusherhack.client.api.setting.EntityTypeListSetting;
import org.rusherhack.core.setting.BooleanSetting;
import org.rusherhack.core.setting.EnumSetting;
import org.rusherhack.core.setting.NullSetting;
import org.rusherhack.core.setting.NumberSetting;
import org.rusherhack.core.setting.StringSetting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Meteor-style setting declarations backed by RusherHack settings.
 * Meteor setting groups become NullSetting parents (RusherHack has no SettingGroup type).
 */
public final class Settings {
    private Settings() {}

    public static class Setting<T> {
        public final String name;
        final org.rusherhack.core.setting.Setting<?> rh;
        Setting(org.rusherhack.core.setting.Setting<?> rh) { this.rh = rh; this.name = rh.getName(); }
        @SuppressWarnings("unchecked")
        public T get() { return (T) rh.getValue(); }
        public org.rusherhack.core.setting.Setting<?> rh() { return rh; }
    }

    public static final class EntitySetSetting extends Setting<Set<EntityType<?>>> {
        private final EntityTypeListSetting list;
        EntitySetSetting(EntityTypeListSetting list) { super(list); this.list = list; }
        @Override
        public Set<EntityType<?>> get() {
            Collection<EntityType<?>> c = list.getList();
            return c instanceof Set<?> set ? (Set<EntityType<?>>) set : new LinkedHashSet<>(c);
        }
    }

    public static final class SettingGroup implements Iterable<Setting<?>> {
        final String name;
        final NullSetting parent; // null for the default group
        final List<org.rusherhack.core.setting.Setting<?>> members = new ArrayList<>();
        final List<Setting<?>> wrappers = new ArrayList<>();
        public java.util.Iterator<Setting<?>> iterator() { return wrappers.iterator(); }
        SettingGroup(String name, boolean isDefault) {
            this.name = name;
            this.parent = isDefault ? null : new NullSetting(name);
        }
        public <T> Setting<T> add(Setting<T> s) {
            members.add(s.rh);
            wrappers.add(s);
            return s;
        }
    }

    public static final class SettingsHolder implements Iterable<SettingGroup> {
        @Override
        public java.util.Iterator<SettingGroup> iterator() { return groups.iterator(); }
        final List<SettingGroup> groups = new ArrayList<>();
        final SettingGroup def = new SettingGroup("General", true);
        public SettingsHolder() { groups.add(def); }
        public SettingGroup getDefaultGroup() { return def; }
        public SettingGroup createGroup(String name) {
            SettingGroup g = new SettingGroup(name, false);
            groups.add(g);
            return g;
        }
        public List<org.rusherhack.core.setting.Setting<?>> build() {
            List<org.rusherhack.core.setting.Setting<?>> out = new ArrayList<>();
            for (SettingGroup g : groups) {
                if (g.parent == null) out.addAll(g.members);
                else if (!g.members.isEmpty()) {
                    g.parent.addSubSettings(g.members.toArray(new org.rusherhack.core.setting.Setting<?>[0]));
                    out.add(g.parent);
                }
            }
            return out;
        }
    }

    abstract static class Base<B extends Base<B, T>, T> {
        String name = "unnamed";
        String description = "";
        T defaultValue;
        BooleanSupplier visible;
        @SuppressWarnings("unchecked") B self() { return (B) this; }
        public B name(String n) { name = n; return self(); }
        public B description(String d) { description = d; return self(); }
        public B defaultValue(T v) { defaultValue = v; return self(); }
        public B visible(BooleanSupplier v) { visible = v; return self(); }
        void apply(org.rusherhack.core.setting.Setting<?> s) {
            if (visible != null) s.setVisibility(visible);
        }
    }

    public static final class BoolSetting {
        private BoolSetting() {}
        public static final class Builder extends Base<Builder, Boolean> {
            public Builder() { defaultValue = false; }
            public Setting<Boolean> build() {
                BooleanSetting s = new BooleanSetting(name, description, defaultValue);
                apply(s);
                return new Setting<>(s);
            }
        }
    }

    public static final class StringSettingB {
        private StringSettingB() {}
        public static final class Builder extends Base<Builder, String> {
            public Builder() { defaultValue = ""; }
            public Setting<String> build() {
                StringSetting s = new StringSetting(name, description, defaultValue);
                apply(s);
                return new Setting<>(s);
            }
        }
    }

    public static final class DoubleSetting {
        private DoubleSetting() {}
        public static final class Builder extends Base<Builder, Double> {
            Double min, max;
            public Builder() { defaultValue = 0.0; }
            public Builder defaultValue(double v) { defaultValue = v; return this; }
            public Builder min(double v) { min = v; return this; }
            public Builder max(double v) { max = v; return this; }
            public Builder range(double a, double b) { min = a; max = b; return this; }
            public Builder sliderMin(double v) { return this; }
            public Builder sliderMax(double v) { return this; }
            public Builder sliderRange(double a, double b) { return this; }
            public Setting<Double> build() {
                NumberSetting<Double> s = new NumberSetting<>(name, description, defaultValue,
                    min != null ? min : -Double.MAX_VALUE, max != null ? max : Double.MAX_VALUE);
                apply(s);
                return new Setting<>(s);
            }
        }
    }

    public static final class IntSetting {
        private IntSetting() {}
        public static final class Builder extends Base<Builder, Integer> {
            Integer min, max;
            public Builder() { defaultValue = 0; }
            public Builder min(int v) { min = v; return this; }
            public Builder max(int v) { max = v; return this; }
            public Builder range(int a, int b) { min = a; max = b; return this; }
            public Builder sliderMin(int v) { return this; }
            public Builder sliderMax(int v) { return this; }
            public Builder sliderRange(int a, int b) { return this; }
            public Setting<Integer> build() {
                NumberSetting<Integer> s = new NumberSetting<>(name, description, defaultValue,
                    min != null ? min : Integer.MIN_VALUE, max != null ? max : Integer.MAX_VALUE);
                apply(s);
                return new Setting<>(s);
            }
        }
    }

    public static final class EnumSettingB {
        private EnumSettingB() {}
        public static final class Builder<E extends Enum<E>> extends Base<Builder<E>, E> {
            @SuppressWarnings("unchecked")
            public Setting<E> build() {
                EnumSetting<E> s = new EnumSetting<>(name, description, defaultValue);
                apply(s);
                return new Setting<>(s);
            }
        }
    }

    public static final class EntityTypeListSettingB {
        private EntityTypeListSettingB() {}
        public static final class Builder extends Base<Builder, EntityType<?>[]> {
            public Builder() { defaultValue = new EntityType<?>[0]; }
            public Builder defaultValue(EntityType<?>... v) { defaultValue = v == null ? new EntityType<?>[0] : v; return this; }
            /** Meteor's onlyAttackable only filters the picker UI; RusherHack's list has no equivalent filter. */
            public Builder onlyAttackable() { return this; }
            public EntitySetSetting build() {
                EntityTypeListSetting s = new EntityTypeListSetting(name, description, defaultValue);
                apply(s);
                return new EntitySetSetting(s);
            }
        }
    }
}
