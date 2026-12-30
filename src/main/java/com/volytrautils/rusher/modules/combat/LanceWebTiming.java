package com.volytrautils.rusher.modules.combat;

import com.volytrautils.rusher.compat.Settings.*;
import com.volytrautils.rusher.compat.Settings.Setting;
import com.volytrautils.rusher.compat.*;
import com.volytrautils.rusher.events.Events;
import com.volytrautils.rusher.mixin.*;
import org.rusherhack.core.event.subscribe.Subscribe;
import org.rusherhack.core.event.stage.Stage;
import static com.volytrautils.rusher.compat.VuModule.mc;

final class LanceWebTiming {
    private LanceWebTiming() {}

    static boolean canStart(int now, int lastVolley, int period, boolean couchReady) {
        if (lastVolley < 0) return true;
        long elapsed = (long) now - lastVolley;
        return couchReady && elapsed >= Math.max(10, period);
    }
}
