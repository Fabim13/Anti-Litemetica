package de.fabi.antiprinter;

import java.util.ArrayDeque;
import java.util.Deque;
import org.bukkit.block.Block;

/** Per-player state. Main thread only. */
final class PlayerData {

    private static final long BREAK_MEMORY_MILLIS = 1000L;

    private final Deque<Long> blockedClicks = new ArrayDeque<>();
    private Block lastBroken;
    private long lastBrokenAt;
    long nextPlayerMessage;
    long nextReport;

    void addBlockedClick(long now) {
        blockedClicks.addLast(now);
    }

    int countBlockedClicks(long now, long windowMillis) {
        while (!blockedClicks.isEmpty() && blockedClicks.peekFirst() <= now - windowMillis) {
            blockedClicks.removeFirst();
        }
        return blockedClicks.size();
    }

    void rememberBroken(Block block, long now) {
        lastBroken = block;
        lastBrokenAt = now;
    }

    boolean hasJustBroken(Block block, long now) {
        return block.equals(lastBroken) && now - lastBrokenAt <= BREAK_MEMORY_MILLIS;
    }
}
