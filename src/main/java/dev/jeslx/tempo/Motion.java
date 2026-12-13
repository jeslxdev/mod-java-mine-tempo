package dev.jeslx.tempo;

/** Estimated horizontal displacement in blocks per tick, from consecutive server positions. */
record Motion(double x, double z) {
    static final Motion STOP = new Motion(0, 0);
    private static final double LIMIT = 0.32;

    static Motion between(double dx, double dz) {
        double length = Math.hypot(dx, dz);
        // Ignore discontinuities such as teleports, as well as near-zero jitter.
        if (!Double.isFinite(length) || length > 1 || length < .001) return STOP;
        double scale = Math.min(1, LIMIT / length);
        return new Motion(dx * scale, dz * scale);
    }

    Motion resume(boolean rescue, boolean clearPath) {
        return rescue || !clearPath ? STOP : this;
    }
}
