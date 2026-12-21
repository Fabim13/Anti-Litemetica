package de.fabi.antiprinter;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

final class PrinterListener implements Listener {

    private static final double STANDING_EYES = 1.62;
    private static final double SNEAKING_EYES = 1.27;
    private static final long PLAYER_MESSAGE_COOLDOWN = 5000L;

    private final AntiPrinterPlugin plugin;
    private final Map<UUID, PlayerData> players = new HashMap<>();

    PrinterListener(AntiPrinterPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        Player player = event.getPlayer();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || isExempt(player)) {
            return;
        }

        Settings settings = plugin.settings();
        PlayerData data = data(player);
        Location location = player.getLocation();
        double miss = missAngle(player, location, block.getX(), block.getY(), block.getZ());
        boolean looking = miss <= settings.toleranceDegrees();

        if (settings.signatureCheck() && hasPrinterHit(event, location, looking)) {
            block(event, player, data);
            addViolation(player, data, "Klickmuster");
            return;
        }

        if (!settings.lookCheck() || looking) {
            return;
        }
        // The rotation belonging to this click arrives after it, so a fast turn also looks like a
        // miss here. Only count it once the following rotations have not hit the block either.
        data.pending.add(new PlayerData.PendingClick(
            block.getWorld().getUID(), block.getX(), block.getY(), block.getZ()));
        if (miss > settings.instantBlockDegrees() || data.isStrict(System.currentTimeMillis())) {
            block(event, player, data);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        int limit = plugin.settings().maxBlocksPerSecond();
        if (limit == 0 || isExempt(player)) {
            return;
        }
        if (!data(player).tryPlace(System.currentTimeMillis(), limit)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        PlayerData data = players.get(event.getPlayer().getUniqueId());
        if (data != null && !data.pending.isEmpty()) {
            clearMatching(event.getPlayer(), event.getTo(), data);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        players.remove(event.getPlayer().getUniqueId());
    }

    /** Runs every tick and turns clicks that never matched a rotation into violations. */
    void tick() {
        for (Map.Entry<UUID, PlayerData> entry : players.entrySet()) {
            PlayerData data = entry.getValue();
            if (data.pending.isEmpty()) {
                continue;
            }
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) {
                data.pending.clear();
                continue;
            }
            clearMatching(player, player.getLocation(), data);
            int confirmed = 0;
            Iterator<PlayerData.PendingClick> iterator = data.pending.iterator();
            while (iterator.hasNext()) {
                PlayerData.PendingClick click = iterator.next();
                if (click.cleared) {
                    iterator.remove();
                } else if (--click.ticksLeft <= 0) {
                    iterator.remove();
                    confirmed++;
                }
            }
            for (int i = 0; i < confirmed; i++) {
                addViolation(player, data, "Blickrichtung");
            }
        }
    }

    int violations(Player player) {
        PlayerData data = players.get(player.getUniqueId());
        return data == null ? 0 : data.countViolations(System.currentTimeMillis(), plugin.settings().windowMillis());
    }

    boolean isStrict(Player player) {
        PlayerData data = players.get(player.getUniqueId());
        return data != null && data.isStrict(System.currentTimeMillis());
    }

    private void clearMatching(Player player, Location location, PlayerData data) {
        double tolerance = plugin.settings().toleranceDegrees();
        UUID world = location.getWorld().getUID();
        for (PlayerData.PendingClick click : data.pending) {
            if (!click.cleared && (!click.world.equals(world)
                || missAngle(player, location, click.x, click.y, click.z) <= tolerance)) {
                click.cleared = true;
            }
        }
    }

    private static boolean hasPrinterHit(PlayerInteractEvent event, Location location, boolean looking) {
        Vector hit = event.getClickedPosition();
        if (hit == null || !ClickMath.isPrinterHit(hit.getX(), hit.getY(), hit.getZ())) {
            return false;
        }
        // Looking straight up or down from the exact middle of a block hits the grid legitimately.
        return !(looking && Math.abs(location.getPitch()) > 89.5F);
    }

    /** Smallest miss over the possible eye heights, as sneaking may change around the click. */
    private static double missAngle(Player player, Location location, int x, int y, int z) {
        AttributeInstance attribute = player.getAttribute(Attribute.SCALE);
        double scale = attribute == null ? 1.0 : attribute.getValue();
        double best = Double.MAX_VALUE;
        for (double eyes : new double[] {player.getEyeHeight(), STANDING_EYES * scale, SNEAKING_EYES * scale}) {
            best = Math.min(best, ClickMath.missAngle(location.getX(), location.getY() + eyes, location.getZ(),
                location.getYaw(), location.getPitch(), x, y, z));
        }
        return best;
    }

    private void block(PlayerInteractEvent event, Player player, PlayerData data) {
        event.setCancelled(true);
        long now = System.currentTimeMillis();
        String message = plugin.settings().playerMessage();
        // Stay quiet on a single odd click, it may have been a fast turn.
        boolean suspicious = data.isStrict(now) || data.countViolations(now, plugin.settings().windowMillis()) > 0;
        if (suspicious && !message.isEmpty() && now >= data.nextPlayerMessage) {
            data.nextPlayerMessage = now + PLAYER_MESSAGE_COOLDOWN;
            player.sendMessage(MiniMessage.miniMessage().deserialize(message));
        }
    }

    private void addViolation(Player player, PlayerData data, String reason) {
        Settings settings = plugin.settings();
        long now = System.currentTimeMillis();
        if (data.addViolation(now, settings.windowMillis()) < settings.threshold()) {
            return;
        }
        boolean alreadyStrict = data.isStrict(now);
        data.strictUntil = now + settings.strictMillis();
        if (!alreadyStrict) {
            report(player, reason, settings);
        }
    }

    private void report(Player player, String reason, Settings settings) {
        plugin.getLogger().info(String.format(Locale.ROOT,
            "%s benutzt vermutlich einen Printer (%s)", player.getName(), reason));
        if (!settings.staffMessage().isEmpty()) {
            Component message = MiniMessage.miniMessage().deserialize(settings.staffMessage()
                .replace("{player}", player.getName())
                .replace("{reason}", reason));
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.hasPermission("antiprinter.notify")) {
                    online.sendMessage(message);
                }
            }
        }
        if (!settings.commands().isEmpty()) {
            // A kick must not run inside the interact event.
            String name = player.getName();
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

    private PlayerData data(Player player) {
        return players.computeIfAbsent(player.getUniqueId(), id -> new PlayerData());
    }
}
