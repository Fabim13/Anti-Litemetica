package de.fabi.antiprinter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/** Per-player state. Main thread only. */
final class PlayerData {

    /** A click that missed the view direction and waits for the next rotation packets. */
    static final class PendingClick {
        final UUID world;
        final int x;
        final int y;
        final int z;
        int ticksLeft = 4;
        boolean cleared;

        PendingClick(UUID world, int x, int y, int z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    final List<PendingClick> pending = new ArrayList<>();
    final Deque<Long> violations = new ArrayDeque<>();
    final Deque<Long> placements = new ArrayDeque<>();
    long strictUntil;
    long nextPlayerMessage;

    boolean isStrict(long now) {
        return now < strictUntil;
    }

    /** Adds a violation and returns how many lie within the window. */
    int addViolation(long now, long windowMillis) {
        violations.addLast(now);
        return countViolations(now, windowMillis);
    }

    int countViolations(long now, long windowMillis) {
        prune(violations, now - windowMillis);
        return violations.size();
    }

    /** Returns false if another placement would exceed the limit. */
    boolean tryPlace(long now, int maxPerSecond) {
        prune(placements, now - 1000L);
        if (placements.size() >= maxPerSecond) {
            return false;
        }
        placements.addLast(now);
        return true;
    }

    private static void prune(Deque<Long> times, long oldest) {
        while (!times.isEmpty() && times.peekFirst() <= oldest) {
            times.removeFirst();
        }
    }
}
