package de.fabi.antiprinter;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

final class PrinterListener implements Listener {

    private static final long PLAYER_MESSAGE_COOLDOWN = 5000L;
    private static final double SAME_COLUMN = 1.0E-3;

    private final AntiPrinterPlugin plugin;
    private final Map<UUID, PlayerData> players = new HashMap<>();

    PrinterListener(AntiPrinterPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        // The printer only ever clicks with the main hand.
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Block block = event.getClickedBlock();
        Vector hit = event.getClickedPosition();
        BlockFace face = event.getBlockFace();
        if (block == null || hit == null || !PrinterClick.matches(hit.getX(), hit.getY(), hit.getZ(), face)) {
            return;
        }

        Player player = event.getPlayer();
        long now = System.currentTimeMillis();
        if (isExempt(player) || isStraightLook(player, block, hit, face)) {
            return;
        }
        PlayerData data = players.computeIfAbsent(player.getUniqueId(), id -> new PlayerData());
        // Tweakeroo's "break replace" clicks the centre of a block the player has just broken.
        if (PrinterClick.isCentre(hit.getX(), hit.getY(), hit.getZ()) && data.hasJustBroken(block, now)) {
            return;
        }

        event.setCancelled(true);
        data.addBlockedClick(now);
        if (data.countBlockedClicks(now, plugin.settings().windowMillis()) >= plugin.settings().threshold()) {
            tell(player, data, now);
            report(player, data, now);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        players.computeIfAbsent(event.getPlayer().getUniqueId(), id -> new PlayerData())
            .rememberBroken(event.getBlock(), System.currentTimeMillis());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        players.remove(event.getPlayer().getUniqueId());
    }

    int blockedClicks(Player player) {
        PlayerData data = players.get(player.getUniqueId());
        return data == null ? 0
            : data.countBlockedClicks(System.currentTimeMillis(), plugin.settings().windowMillis());
    }

    /**
     * Someone standing exactly in the middle of a block, for example after a teleport, who looks
     * straight up or down really does hit the exact middle. The hit is then in the player's column.
     */
    private static boolean isStraightLook(Player player, Block block, Vector hit, BlockFace face) {
        if (face != BlockFace.UP && face != BlockFace.DOWN) {
            return false;
        }
        Location location = player.getLocation();
        return Math.abs(block.getX() + hit.getX() - location.getX()) < SAME_COLUMN
            && Math.abs(block.getZ() + hit.getZ() - location.getZ()) < SAME_COLUMN;
    }

    private void tell(Player player, PlayerData data, long now) {
        String message = plugin.settings().playerMessage();
        if (!message.isEmpty() && now >= data.nextPlayerMessage) {
            data.nextPlayerMessage = now + PLAYER_MESSAGE_COOLDOWN;
            player.sendMessage(MiniMessage.miniMessage().deserialize(message));
        }
    }

    private void report(Player player, PlayerData data, long now) {
        if (now < data.nextReport) {
            return;
        }
        Settings settings = plugin.settings();
        data.nextReport = now + settings.windowMillis();
        String name = player.getName();
        plugin.getLogger().info(name + " benutzt Litematica Printer, die Klicks werden blockiert.");
        if (!settings.staffMessage().isEmpty()) {
            Component message = MiniMessage.miniMessage().deserialize(settings.staffMessage()
                .replace("{player}", name)
                .replace("{reason}", "Klickmuster"));
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.hasPermission("antiprinter.notify")) {
                    online.sendMessage(message);
                }
            }
        }
        if (!settings.commands().isEmpty()) {
            // A kick must not run inside the interact event.
            Bukkit.getScheduler().runTask(plugin, () -> {
                for (String command : settings.commands()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("{player}", name));
                }
            });
        }
    }

    private boolean isExempt(Player player) {
        Settings settings = plugin.settings();
        return player.hasPermission("antiprinter.bypass")
            || settings.exemptCreative() && player.getGameMode() == GameMode.CREATIVE
            // Floodgate gives Bedrock players UUIDs whose upper half is zero.
            || settings.exemptBedrock() && player.getUniqueId().getMostSignificantBits() == 0L;
    }
}
