package com.volytrautils.rusher.compat;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Replaces Meteor's IPlayerMoveC2SPacket tag mixin. Modules tag the movement packets they send
 * themselves so they can recognise them later. Weak keys so packets are not kept alive.
 */
public final class PacketTags {
    private static final Map<Object, Integer> TAGS = Collections.synchronizedMap(new WeakHashMap<>());

    private PacketTags() {}

    public static void setTag(Object packet, int tag) { TAGS.put(packet, tag); }

    public static int getTag(Object packet) {
        Integer t = TAGS.get(packet);
        return t == null ? 0 : t;
    }
}
