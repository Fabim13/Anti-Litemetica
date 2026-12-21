package de.fabi.antiprinter;

import org.bukkit.block.BlockFace;

/** Recognises the click positions that Litematica Printer computes instead of ray tracing. */
final class PrinterClick {

    // The offsets are sent as floats and 0.25, 0.5 and 0.75 are exact, so barely any slack is needed.
    private static final double EPSILON = 1.0E-7;

    private PrinterClick() {
    }

    /**
     * Checks an offset inside the clicked block against every position the mod can send:
     * <ul>
     *   <li>the block centre (interactions, stacking, print in air)</li>
     *   <li>the centre of the clicked face (default)</li>
     *   <li>0.25 or 0.75 on both axes of the face (guessed block states)</li>
     *   <li>the middle of a side face at height 0.25 or 0.75 (slabs)</li>
     * </ul>
     */
    static boolean matches(double x, double y, double z, BlockFace face) {
        if (isCentre(x, y, z)) {
            return true;
        }
        return switch (face) {
            case UP -> is(y, 1.0) && matchesFace(x, z);
            case DOWN -> is(y, 0.0) && matchesFace(x, z);
            case SOUTH -> is(z, 1.0) && matchesSide(x, y);
            case NORTH -> is(z, 0.0) && matchesSide(x, y);
            case EAST -> is(x, 1.0) && matchesSide(z, y);
            case WEST -> is(x, 0.0) && matchesSide(z, y);
            default -> false;
        };
    }

    static boolean isCentre(double x, double y, double z) {
        return is(x, 0.5) && is(y, 0.5) && is(z, 0.5);
    }

    private static boolean matchesSide(double horizontal, double y) {
        return matchesFace(horizontal, y) || is(horizontal, 0.5) && isQuarter(y);
    }

    private static boolean matchesFace(double a, double b) {
        return is(a, 0.5) && is(b, 0.5) || isQuarter(a) && isQuarter(b);
    }

    private static boolean isQuarter(double value) {
        return is(value, 0.25) || is(value, 0.75);
    }

    private static boolean is(double value, double expected) {
        return Math.abs(value - expected) < EPSILON;
    }
}
