package de.fabi.antiprinter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class ClickMathTest {

    @Test
    void recognisesEveryPointThePrinterSends() {
        assertTrue(ClickMath.isPrinterHit(0.5, 1.0, 0.5));   // default face centre
        assertTrue(ClickMath.isPrinterHit(0.5, 0.5, 0.5));   // interaction and air placement
        assertTrue(ClickMath.isPrinterHit(0.0, 0.75, 0.5));  // slabs
        assertTrue(ClickMath.isPrinterHit(0.25, 0.0, 0.75)); // guessed hit vectors
    }

    @Test
    void realClicksHitTheirBlockAndAreNotPrinterPoints() {
        Random random = new Random(42);
        for (int i = 0; i < 200_000; i++) {
            double ex = random.nextDouble();
            double ey = 65.62;
            double ez = random.nextDouble();
            // Random point on the top face of a nearby block, viewed from above.
            int bx = random.nextInt(7) - 3;
            int bz = random.nextInt(7) - 3;
            double hx = bx + random.nextFloat();
            double hz = bz + random.nextFloat();
            double dx = hx - ex;
            double dy = 64.0 - ey;
            double dz = hz - ez;
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float pitch = (float) Math.toDegrees(-Math.atan2(dy, Math.hypot(dx, dz)));
            // The iteration converges slowly on grazing hits, far below the 5 degree tolerance.
            assertEquals(0.0, ClickMath.missAngle(ex, ey, ez, yaw, pitch, bx, 63, bz), 0.1);
            assertFalse(ClickMath.isPrinterHit(hx - bx, 1.0, hz - bz));
        }
    }

    @Test
    void measuresHowFarTheViewIsOff() {
        // Eye in the middle of block 0/65/0, target three blocks along +z.
        assertEquals(0.0, ClickMath.missAngle(0.5, 65.5, 0.5, 0F, 0F, 0, 65, 3), 0.01);
        assertEquals(180.0, ClickMath.missAngle(0.5, 65.5, 0.5, 180F, 0F, 0, 65, 3), 15.0);
        double side = ClickMath.missAngle(0.5, 65.5, 0.5, 90F, 0F, 0, 65, 3);
        assertTrue(side > 70 && side < 90, "was " + side);
        assertEquals(0.0, ClickMath.missAngle(0.5, 65.5, 0.5, 0F, 0F, 0, 65, 0), 0.01);
    }
}
