package dev.nxxyasi.antixraymining.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Manages plugin configuration with type-safe access.
 *
 * @author nxxyasi
 */
public final class ConfigManager {

    private final Plugin plugin;
    private final MiniMessage miniMessage;

    private int revealDistance;
    private int checkInterval;
    private Material disguiseBlock;
    private Set<Material> hiddenOres;
    private Set<String> enabledWorlds;
    private boolean debug;

    // Messages
    private Component reloadMessage;
    private Component noPermissionMessage;

    /**
     * Creates a new ConfigManager.
     *
     * @param plugin The plugin instance
     */
    public ConfigManager(@NotNull Plugin plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
        this.hiddenOres = EnumSet.noneOf(Material.class);
        reload();
    }

    /**
     * Reloads configuration from disk.
     */
    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        FileConfiguration config = plugin.getConfig();

        this.revealDistance = config.getInt("reveal-distance", 4);
        this.checkInterval = config.getInt("check-interval", 5);
        this.debug = config.getBoolean("debug", false);

        // Parse disguise block
        String disguiseBlockName = config.getString("disguise-block", "STONE");
        this.disguiseBlock = parseMaterial(disguiseBlockName, Material.STONE);

        // Parse hidden ores
        this.hiddenOres.clear();
        var oresSection = config.getConfigurationSection("hidden-ores");
        if (oresSection != null) {
            for (String oreName : oresSection.getKeys(false)) {
                if (oresSection.getBoolean(oreName, true)) {
                    Material ore = parseMaterial(oreName, null);
                    if (ore != null) {
                        hiddenOres.add(ore);
                    }
                }
            }
        }

        // Parse enabled worlds
        List<String> worldsList = config.getStringList("enabled-worlds");
        this.enabledWorlds = Set.copyOf(worldsList);

        // Parse messages
        this.reloadMessage = miniMessage.deserialize(
                config.getString("messages.reload", "<green>AntiXrayMining config reloaded!")
        );
        this.noPermissionMessage = miniMessage.deserialize(
                config.getString("messages.no-permission", "<red>You don't have permission to do that!")
        );

        if (debug) {
            plugin.getSLF4JLogger().info("Config loaded: distance={}, interval={}, ores={}",
                    revealDistance, checkInterval, hiddenOres.size());
        }
    }

    private Material parseMaterial(String name, Material defaultValue) {
        try {
            return Material.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getSLF4JLogger().warn("Invalid material '{}', using default", name);
            return defaultValue;
        }
    }

    /**
     * Gets the reveal distance squared for distance comparisons.
     *
     * @return The reveal distance squared
     */
    public int getRevealDistanceSquared() {
        return revealDistance * revealDistance;
    }

    /**
     * Gets the raw reveal distance.
     *
     * @return The reveal distance in blocks
     */
    public int getRevealDistance() {
        return revealDistance;
    }

    /**
     * Gets the check interval in ticks.
     *
     * @return The check interval
     */
    public int getCheckInterval() {
        return checkInterval;
    }

    /**
     * Gets the disguise block type.
     *
     * @return The material to disguise ores as
     */
    @NotNull
    public Material getDisguiseBlock() {
        return disguiseBlock;
    }

    /**
     * Checks if a material is a hidden ore type.
     *
     * @param material The material to check
     * @return true if this ore should be hidden
     */
    public boolean isHiddenOre(@NotNull Material material) {
        return hiddenOres.contains(material);
    }

    /**
     * Gets the appropriate disguise for a specific ore location.
     *
     * @param oreMaterial The ore material
     * @return The material to disguise as
     */
    @NotNull
    public Material getDisguiseFor(@NotNull Material oreMaterial) {
        // Use deepslate for deepslate ores
        if (oreMaterial.name().startsWith("DEEPSLATE_")) {
            return Material.DEEPSLATE;
        }
        // Use netherrack for nether ores
        if (oreMaterial.name().startsWith("NETHER_") || oreMaterial == Material.ANCIENT_DEBRIS) {
            return Material.NETHERRACK;
        }
        return disguiseBlock;
    }

    /**
     * Checks if the plugin is enabled in a specific world.
     *
     * @param worldName The world name
     * @return true if enabled
     */
    public boolean isWorldEnabled(@NotNull String worldName) {
        return enabledWorlds.isEmpty() || enabledWorlds.contains(worldName);
    }

    /**
     * Checks if debug mode is enabled.
     *
     * @return true if debug mode is on
     */
    public boolean isDebug() {
        return debug;
    }

    @NotNull
    public Component getReloadMessage() {
        return reloadMessage;
    }

    @NotNull
    public Component getNoPermissionMessage() {
        return noPermissionMessage;
    }

    /**
     * Gets the set of hidden ore materials (unmodifiable).
     *
     * @return Set of hidden ore materials
     */
    @NotNull
    public Set<Material> getHiddenOres() {
        return Set.copyOf(hiddenOres);
    }
}
