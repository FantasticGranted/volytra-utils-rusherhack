package com.volytrautils.rusher.util;

import com.volytrautils.rusher.compat.Settings.*;
import com.volytrautils.rusher.compat.Settings.Setting;
import com.volytrautils.rusher.compat.*;
import com.volytrautils.rusher.events.Events;
import com.volytrautils.rusher.mixin.*;
import org.rusherhack.core.event.subscribe.Subscribe;
import org.rusherhack.core.event.stage.Stage;
import static com.volytrautils.rusher.compat.VuModule.mc;

/**
 * Acceleration-based elytra flight helper, ported from VolytraFly's FlightPhysics
 * (Volizray/VolytraFly-Addon). Speed ramps along a plateau curve instead of
 * jumping straight to the max speed.
 */
public final class AccelFlight {
    public static final int ACCELERATION_DELAY_TICKS = 1;

    public record Config(
        double startHorizontal,
        double maxHorizontal,
        double plateauHorizontal,
        double stepHorizontal,
        double startVertical,
        double maxVertical,
        double plateauVertical,
        double stepVertical,
        boolean accelerateUpward
    ) {
        public static Config horizontalOnly(double start, double max, double plateau, double step) {
            return new Config(start, max, plateau, step, start, max, plateau, step, false);
        }
    }

    private double acceleration;
    private double verticalAcceleration;
    private boolean atMaxSpeed;
    private boolean atMaxVerticalSpeed;
    private int accelerationDelayTicks;
    private int verticalAccelerationDelayTicks;

    public AccelFlight() {
        reset(Config.horizontalOnly(1.0, 3.0, 3.0, 0.3));
    }

    public void reset(Config config) {
        atMaxSpeed = false;
        accelerationDelayTicks = 0;
        acceleration = Math.min(config.startHorizontal(), config.maxHorizontal());
        if (acceleration >= config.maxHorizontal()) atMaxSpeed = true;

        atMaxVerticalSpeed = false;
        verticalAccelerationDelayTicks = 0;
        verticalAcceleration = Math.min(config.startVertical(), config.maxVertical());
        if (verticalAcceleration >= config.maxVertical()) atMaxVerticalSpeed = true;
    }

    public void resetHorizontal(Config config) {
        atMaxSpeed = false;
        accelerationDelayTicks = 0;
        acceleration = Math.min(config.startHorizontal(), config.maxHorizontal());
        if (acceleration >= config.maxHorizontal()) atMaxSpeed = true;
    }

    public void resetVertical(Config config) {
        atMaxVerticalSpeed = false;
        verticalAccelerationDelayTicks = 0;
        verticalAcceleration = Math.min(config.startVertical(), config.maxVertical());
        if (verticalAcceleration >= config.maxVertical()) atMaxVerticalSpeed = true;
    }

    /** Advance the horizontal ramp. Call once per tick while gliding. */
    public void tickHorizontal(boolean moving, Config config) {
        if (!moving) {
            resetHorizontal(config);
            return;
        }
        if (atMaxSpeed) {
            acceleration = config.maxHorizontal();
            return;
        }
        if (accelerationDelayTicks < ACCELERATION_DELAY_TICKS) {
            accelerationDelayTicks++;
            return;
        }
        acceleration = nextSpeedFor(acceleration, config.stepHorizontal(), config.plateauHorizontal(), config.maxHorizontal());
        if (acceleration >= config.maxHorizontal()) {
            acceleration = config.maxHorizontal();
            atMaxSpeed = true;
        }
    }

    /** Advance the vertical ramp. movingSign: +1 up, -1 down, 0 none. */
    public void tickVertical(int movingSign, Config config) {
        if (movingSign == 0) {
            resetVertical(config);
            return;
        }
        if (movingSign > 0 && !config.accelerateUpward()) {
            resetVertical(config);
            return;
        }
        if (atMaxVerticalSpeed) {
            verticalAcceleration = config.maxVertical();
            return;
        }
        if (verticalAccelerationDelayTicks < ACCELERATION_DELAY_TICKS) {
            verticalAccelerationDelayTicks++;
            return;
        }
        verticalAcceleration = nextSpeedFor(
            verticalAcceleration, config.stepVertical(), config.plateauVertical(), config.maxVertical()
        );
        if (verticalAcceleration >= config.maxVertical()) {
            verticalAcceleration = config.maxVertical();
            atMaxVerticalSpeed = true;
        }
    }

    public double horizontal() {
        return acceleration;
    }

    public double vertical() {
        return verticalAcceleration;
    }

    public boolean atMaxHorizontal() {
        return atMaxSpeed;
    }

    /**
     * Cap a requested horizontal speed by the current ramp value.
     * Direction is preserved; magnitude becomes min(requested, currentAccel).
     */
    public double capHorizontal(double requested) {
        if (requested <= 0) return 0;
        return Math.min(requested, acceleration);
    }

    public double capVertical(double requested) {
        double mag = Math.abs(requested);
        if (mag <= 0) return 0;
        double capped = Math.min(mag, verticalAcceleration);
        return Math.copySign(capped, requested);
    }

    /** Scale (vx, vz) so horizontal magnitude equals min(current, currentAccel). */
    public double[] scaleHorizontal(double vx, double vz) {
        double h = Math.sqrt(vx * vx + vz * vz);
        if (h < 1e-9) return new double[]{0, 0};
        double target = Math.min(h, acceleration);
        double s = target / h;
        return new double[]{vx * s, vz * s};
    }

    // --- VolytraFly plateau curve ---

    private static double curveGain(double currentSpeed, double step, double plateau) {
        if (plateau <= 0) return 0;
        double remainingToPlateau = Math.max(0, plateau - currentSpeed);
        return step * (remainingToPlateau / plateau);
    }

    public static double nextSpeedFor(double currentSpeed, double step, double plateau, double cap) {
        return Math.min(currentSpeed + curveGain(currentSpeed, step, plateau), cap);
    }

    public static double rewindSpeedFor(double currentSpeed, double step, double plateau, double floor, int ticks) {
        double speed = currentSpeed;
        for (int i = 0; i < ticks && speed > floor; i++) {
            speed = Math.max(floor, speed - curveGain(speed, step, plateau));
        }
        return speed;
    }
}
