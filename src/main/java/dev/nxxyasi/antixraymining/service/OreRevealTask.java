package dev.nxxyasi.antixraymining.service;

import dev.nxxyasi.antixraymining.config.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Scheduled task that periodically updates ore visibility for all online players.
 *
 * @author nxxyasi
 */
public final class OreRevealTask {

    private final Plugin plugin;
    private final ConfigManager config;
    private final OreRevealService oreService;

    @Nullable
    private BukkitTask task;

    /**
     * Creates a new OreRevealTask.
     *
     * @param plugin     The plugin instance
     * @param config     The configuration manager
     * @param oreService The ore reveal service
     */
    public OreRevealTask(
            @NotNull Plugin plugin,
            @NotNull ConfigManager config,
            @NotNull OreRevealService oreService
    ) {
        this.plugin = plugin;
        this.config = config;
        this.oreService = oreService;
    }

    /**
     * Starts the periodic update task.
     */
    public void start() {
        if (task != null) {
            stop();
        }

        int interval = config.getCheckInterval();
        
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, interval, interval);
        
        plugin.getSLF4JLogger().info("Ore reveal task started with {} tick interval", interval);
    }

    /**
     * Stops the periodic update task.
     */
    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
            plugin.getSLF4JLogger().info("Ore reveal task stopped");
        }
    }

    /**
     * Restarts the task (used after config reload).
     */
    public void restart() {
        stop();
        start();
    }

    /**
     * Called every tick interval to update player views.
     */
    private void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Use region scheduler for Folia compatibility
            player.getScheduler().run(plugin, task -> {
                oreService.updatePlayerView(player);
            }, null);
        }
    }

    /**
     * Checks if the task is currently running.
     *
     * @return true if running
     */
    public boolean isRunning() {
        return task != null && !task.isCancelled();
    }
}
