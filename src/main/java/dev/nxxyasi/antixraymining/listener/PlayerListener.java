package dev.nxxyasi.antixraymining.listener;

import dev.nxxyasi.antixraymining.service.OreRevealService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Handles player join, quit, and world change events.
 *
 * @author nxxyasi
 */
public final class PlayerListener implements Listener {

    private final OreRevealService oreService;
    private final ChunkListener chunkListener;

    /**
     * Creates a new PlayerListener.
     *
     * @param oreService    The ore reveal service
     * @param chunkListener The chunk listener for disguise tracking
     */
    public PlayerListener(
            @NotNull OreRevealService oreService,
            @NotNull ChunkListener chunkListener
    ) {
        this.oreService = oreService;
        this.chunkListener = chunkListener;
    }

    /**
     * Initializes ore disguises for joining players.
     *
     * @param event The player join event
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerJoin(@NotNull PlayerJoinEvent event) {
        oreService.onPlayerJoin(event.getPlayer());
        chunkListener.onPlayerJoin(event.getPlayer());
    }

    /**
     * Cleans up player data on quit.
     *
     * @param event The player quit event
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerQuit(@NotNull PlayerQuitEvent event) {
        oreService.onPlayerQuit(event.getPlayer());
        chunkListener.clearPlayer(event.getPlayer().getUniqueId());
    }

    /**
     * Re-disguises ores when player changes world.
     *
     * @param event The world change event
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldChange(@NotNull PlayerChangedWorldEvent event) {
        chunkListener.clearPlayer(event.getPlayer().getUniqueId());
        chunkListener.onPlayerJoin(event.getPlayer());
    }
}
