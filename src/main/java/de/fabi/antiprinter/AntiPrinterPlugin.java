package de.fabi.antiprinter;

import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class AntiPrinterPlugin extends JavaPlugin {

    private Settings settings;
    private PrinterListener listener;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        settings = Settings.load(getConfig());
        listener = new PrinterListener(this);
        getServer().getPluginManager().registerEvents(listener, this);
        getServer().getScheduler().runTaskTimer(this, listener::tick, 1L, 1L);
    }

    Settings settings() {
        return settings;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            settings = Settings.load(getConfig());
            sender.sendMessage(Component.text("AntiPrinter wurde neu geladen.", NamedTextColor.GREEN));
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("status")) {
            Player player = Bukkit.getPlayerExact(args[1]);
            if (player == null) {
                sender.sendMessage(Component.text("Spieler nicht gefunden.", NamedTextColor.RED));
                return true;
            }
            sender.sendMessage(Component.text(player.getName() + ": " + listener.violations(player)
                + " Auffälligkeiten, wird gerade "
                + (listener.isStrict(player) ? "streng geprüft." : "normal geprüft."), NamedTextColor.YELLOW));
            return true;
        }
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            String start = args[0].toLowerCase(Locale.ROOT);
            return List.of("reload", "status").stream().filter(s -> s.startsWith(start)).toList();
        }
        return args.length == 2 && args[0].equalsIgnoreCase("status") ? null : List.of();
    }
}
