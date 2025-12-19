package dev.nxxyasi.antixraymining;

import dev.nxxyasi.antixraymining.command.AntiXrayCommand;
import dev.nxxyasi.antixraymining.config.ConfigManager;
import dev.nxxyasi.antixraymining.listener.BlockListener;
import dev.nxxyasi.antixraymining.listener.ChunkListener;
import dev.nxxyasi.antixraymining.listener.PlayerListener;
import dev.nxxyasi.antixraymining.packet.ChunkPacketHandler;
import dev.nxxyasi.antixraymining.service.OreRevealService;
import dev.nxxyasi.antixraymining.service.OreRevealTask;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

/**
 * AntiXrayMining - Reveals ores only when players approach.
 * <p>
 * This plugin provides an alternative anti-xray solution by hiding ore
 * textures until players get within a configured distance. Cheaters using
 * x-ray cannot see ores from far away, ensuring fair gameplay.
 *
 * @author nxxyasi
 * @version 1.0.0
 */
public final class AntiXrayMining extends JavaPlugin {

    private ConfigManager configManager;
    private OreRevealService oreRevealService;
    private OreRevealTask oreRevealTask;
    private ChunkListener chunkListener;
    private ChunkPacketHandler packetHandler;

    @Override
    public void onLoad() {
        // Initialize configuration early for command registration
        this.configManager = new ConfigManager(this);
        
        // Initialize services early
        this.oreRevealService = new OreRevealService(this, configManager);
        this.oreRevealTask = new OreRevealTask(this, configManager, oreRevealService);
        
        // Register commands via lifecycle events (must be in onLoad)
        registerCommands();
    }

    @Override
    public void onEnable() {
        long startTime = System.currentTimeMillis();

        // Initialize packet handler and register as listener
        this.packetHandler = new ChunkPacketHandler(this, configManager);
        packetHandler.register();

        // Register listeners
        registerListeners();

        // Scan already loaded chunks
        scanLoadedChunks();

        // Start the reveal task
        oreRevealTask.start();

        // Initialize online players (for reloads)
        for (Player player : Bukkit.getOnlinePlayers()) {
            oreRevealService.onPlayerJoin(player);
        }

        long loadTime = System.currentTimeMillis() - startTime;
        getSLF4JLogger().info("AntiXrayMining enabled in {}ms! Tracking {} ores.",
                loadTime, oreRevealService.getTrackedOreCount());
    }

    @Override
    public void onDisable() {
        // Stop the reveal task
        if (oreRevealTask != null) {
            oreRevealTask.stop();
        }

        // Clear all tracked data
        if (oreRevealService != null) {
            oreRevealService.clearAll();
        }

        getSLF4JLogger().info("AntiXrayMining disabled!");
    }

    /**
     * Registers all event listeners.
     */
    private void registerListeners() {
        var pluginManager = Bukkit.getPluginManager();
        
        chunkListener = new ChunkListener(this, configManager, oreRevealService);
        pluginManager.registerEvents(chunkListener, this);
        pluginManager.registerEvents(new BlockListener(configManager, oreRevealService), this);
        pluginManager.registerEvents(new PlayerListener(oreRevealService, chunkListener), this);
    }

    /**
     * Registers all commands using Brigadier API.
     */
    private void registerCommands() {
        var command = new AntiXrayCommand(configManager, oreRevealService, oreRevealTask);
        command.register(this);
    }

    /**
     * Scans all currently loaded chunks for ores.
     * Called on startup to handle already loaded chunks.
     */
    private void scanLoadedChunks() {
        int chunkCount = 0;
        
        for (World world : Bukkit.getWorlds()) {
            if (!configManager.isWorldEnabled(world.getName())) {
                continue;
            }
            
            for (Chunk chunk : world.getLoadedChunks()) {
                oreRevealService.scanChunk(chunk);
                chunkCount++;
            }
        }

        if (configManager.isDebug()) {
            getSLF4JLogger().info("Scanned {} loaded chunks on startup", chunkCount);
        }
    }

    /**
     * Gets the configuration manager.
     *
     * @return The config manager
     */
    @NotNull
    public ConfigManager getConfigManager() {
        return configManager;
    }

    /**
     * Gets the ore reveal service.
     *
     * @return The ore reveal service
     */
    @NotNull
    public OreRevealService getOreRevealService() {
        return oreRevealService;
    }

    /**
     * Gets the packet handler.
     *
     * @return The packet handler
     */
    @NotNull
    public ChunkPacketHandler getPacketHandler() {
        return packetHandler;
    }
}
