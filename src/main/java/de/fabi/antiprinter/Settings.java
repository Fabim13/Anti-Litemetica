package de.fabi.antiprinter;

import java.util.List;
import org.bukkit.configuration.file.FileConfiguration;

record Settings(
    int threshold,
    long windowMillis,
    boolean exemptBedrock,
    boolean exemptCreative,
    List<String> commands,
    String playerMessage,
    String staffMessage
) {

    static Settings load(FileConfiguration config) {
        return new Settings(
            Math.max(1, config.getInt("violations.threshold", 3)),
            Math.max(1, config.getInt("violations.window-seconds", 60)) * 1000L,
            config.getBoolean("exempt-bedrock", true),
            config.getBoolean("exempt-creative", false),
            List.copyOf(config.getStringList("commands")),
            config.getString("messages.player", ""),
            config.getString("messages.staff", "")
        );
    }
}
