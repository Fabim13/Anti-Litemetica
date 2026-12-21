package de.fabi.antiprinter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

class PrinterClickTest {

    private static final BlockFace[] FACES = {
        BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    /** Offset on a face, sent through the world position and float the way the client does it. */
    private static boolean click(int block, double a, double b, BlockFace face) {
        double x = face.getModX() != 0 ? (face.getModX() + 1) / 2.0 : a;
        double y = face.getModY() != 0 ? (face.getModY() + 1) / 2.0 : face.getModX() != 0 ? a : b;
        double z = face.getModZ() != 0 ? (face.getModZ() + 1) / 2.0 : b;
        return PrinterClick.matches(wire(block, x), wire(block, y), wire(block, z), face);
    }

    private static double wire(int block, double offset) {
        float sent = (float) (block + offset - block);
        return (double) block + sent - block;
    }

    @Test
    void recognisesEveryPositionThePrinterSends() {
        for (int block : new int[] {0, -61, 1234, -29_999_983}) {
            for (BlockFace face : FACES) {
                assertTrue(click(block, 0.5, 0.5, face));
                assertTrue(PrinterClick.matches(0.5, 0.5, 0.5, face));
                for (double a : new double[] {0.25, 0.75}) {
                    for (double b : new double[] {0.25, 0.75}) {
                        assertTrue(click(block, a, b, face));
                    }
                }
            }
        }
        for (double y : new double[] {0.25, 0.75}) {
            assertTrue(PrinterClick.matches(0.5, y, 1.0, BlockFace.SOUTH));
            assertTrue(PrinterClick.matches(0.0, y, 0.5, BlockFace.WEST));
        }
    }

    @Test
    void ignoresRealClicks() {
        Random random = new Random(7);
        int wrong = 0;
        for (int i = 0; i < 3_000_000; i++) {
            BlockFace face = FACES[random.nextInt(FACES.length)];
            if (click(random.nextInt(2000) - 1000, random.nextDouble(), random.nextDouble(), face)) {
                wrong++;
            }
        }
        assertEquals(0, wrong);
    }

    @Test
    void ignoresNearMissesAndEasyPlaceEdges() {
        assertFalse(PrinterClick.matches(0.5001, 1.0, 0.5, BlockFace.UP));
        assertFalse(PrinterClick.matches(0.5, 1.0, 0.25, BlockFace.UP));
        assertFalse(PrinterClick.matches(0.0, 0.0, 0.5, BlockFace.WEST)); // Easy Place next to a block
        assertFalse(PrinterClick.matches(2.5, 1.0, 0.5, BlockFace.UP));   // accurate placement protocol
        assertFalse(PrinterClick.matches(0.5, 0.0, 0.5, BlockFace.UP));
    }
}
