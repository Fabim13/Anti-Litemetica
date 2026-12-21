package de.fabi.antiprinter;

import java.util.List;
import org.bukkit.configuration.file.FileConfiguration;

record Settings(
    boolean signatureCheck,
    boolean lookCheck,
    double toleranceDegrees,
    double instantBlockDegrees,
    int maxBlocksPerSecond,
    int threshold,
    long windowMillis,
    long strictMillis,
    boolean exemptBedrock,
    boolean exemptCreative,
    List<String> commands,
    String playerMessage,
    String staffMessage
) {

    static Settings load(FileConfiguration config) {
        return new Settings(
            config.getBoolean("signature-check", true),
            config.getBoolean("look-check.enabled", true),
            Math.max(0.0, config.getDouble("look-check.tolerance-degrees", 5.0)),
            Math.max(0.0, config.getDouble("look-check.instant-block-degrees", 45.0)),
            Math.max(0, config.getInt("max-blocks-per-second", 15)),
            Math.max(1, config.getInt("violations.threshold", 3)),
            Math.max(1, config.getInt("violations.window-seconds", 60)) * 1000L,
            Math.max(1, config.getInt("violations.strict-seconds", 30)) * 1000L,
            config.getBoolean("exempt-bedrock", true),
            config.getBoolean("exempt-creative", false),
            List.copyOf(config.getStringList("commands")),
            config.getString("messages.player", ""),
            config.getString("messages.staff", "")
        );
    }
}
