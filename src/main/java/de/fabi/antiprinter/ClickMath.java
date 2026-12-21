package de.fabi.antiprinter;

/** Pure geometry behind the checks, free of Bukkit types so it can be unit tested. */
final class ClickMath {

    /** Slack around the clicked block, covers movement between two client packets. */
    private static final double INFLATE = 0.1;
    private static final double GRID = 0.25;
    private static final double GRID_EPSILON = 1.0E-5;

    private ClickMath() {
    }

    /**
     * Litematica Printer never ray traces. It clicks computed points whose offsets inside the
     * block are always multiples of 0.25 on all three axes. A real crosshair hit lies on the
     * grid on the axis of the clicked face, but not on the other two.
     */
    static boolean isPrinterHit(double x, double y, double z) {
        return onGrid(x) && onGrid(y) && onGrid(z);
    }

    private static boolean onGrid(double value) {
        double steps = value / GRID;
        return Math.abs(steps - Math.rint(steps)) * GRID < GRID_EPSILON;
    }

    /**
     * Angle in degrees between the view direction and the nearest point of the block at
     * (bx, by, bz). 0 means the player is looking at the block.
     */
    static double missAngle(double ex, double ey, double ez, float yaw, float pitch, int bx, int by, int bz) {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double dx = -Math.sin(yawRad) * Math.cos(pitchRad);
        double dy = -Math.sin(pitchRad);
        double dz = Math.cos(yawRad) * Math.cos(pitchRad);

        // Alternate between the closest point on the view ray and the closest point in the box.
        double qx = bx + 0.5;
        double qy = by + 0.5;
        double qz = bz + 0.5;
        for (int i = 0; i < 32; i++) {
            double t = Math.max(0.0, (qx - ex) * dx + (qy - ey) * dy + (qz - ez) * dz);
            qx = clamp(ex + dx * t, bx);
            qy = clamp(ey + dy * t, by);
            qz = clamp(ez + dz * t, bz);
        }

        double vx = qx - ex;
        double vy = qy - ey;
        double vz = qz - ez;
        double length = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (length < 1.0E-6) {
            return 0.0; // eye is inside the block
        }
        double cos = (vx * dx + vy * dy + vz * dz) / length;
        return Math.toDegrees(Math.acos(Math.clamp(cos, -1.0, 1.0)));
    }

    private static double clamp(double value, int blockMin) {
        return Math.clamp(value, blockMin - INFLATE, blockMin + 1.0 + INFLATE);
    }
}
