package dev.nxxyasi.antixraymining.listener;

import dev.nxxyasi.antixraymining.config.ConfigManager;
import dev.nxxyasi.antixraymining.service.OreRevealService;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles chunk load/unload events for ore tracking.
 * Sends disguised blocks immediately when chunks load for players.
 *
 * @author nxxyasi
 */
public final class ChunkListener implements Listener {

    private final Plugin plugin;
    private final ConfigManager config;
    private final OreRevealService oreService;
    
    // Track which chunks each player has received disguises for
    private final Map<UUID, Set<Long>> playerDisguisedChunks;

    /**
     * Creates a new ChunkListener.
     *
     * @param plugin     The plugin instance
     * @param config     The config manager
     * @param oreService The ore reveal service
     */
    public ChunkListener(
            @NotNull Plugin plugin,
            @NotNull ConfigManager config,
            @NotNull OreRevealService oreService
    ) {
        this.plugin = plugin;
        this.config = config;
        this.oreService = oreService;
        this.playerDisguisedChunks = new ConcurrentHashMap<>();
    }

    /**
     * Scans newly loaded chunks for ores and immediately disguises them.
     *
     * @param event The chunk load event
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChunkLoad(@NotNull ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        
        if (!config.isWorldEnabled(chunk.getWorld().getName())) {
            return;
        }

        // Scan chunk for ores synchronously - must complete before disguising
        oreService.scanChunk(chunk);
        
        // Immediately disguise ores for all nearby players
        // Run on next tick to ensure chunk packet is sent first
        long chunkKey = getChunkKey(chunk);
        
        Bukkit.getScheduler().runTask(plugin, () -> {
            for (Player player : chunk.getWorld().getPlayers()) {
                if (isChunkInViewDistance(player, chunk)) {
                    disguiseChunkForPlayer(player, chunk, chunkKey);
                }
            }
        });
    }

    /**
     * Removes tracked ores from unloaded chunks.
     *
     * @param event The chunk unload event
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkUnload(@NotNull ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();
        long chunkKey = getChunkKey(chunk);
        
        oreService.unloadChunk(chunk);
        
        // Clear disguise tracking for this chunk
        playerDisguisedChunks.values().forEach(set -> set.remove(chunkKey));
    }

    /**
     * Disguises chunks as player moves into new areas.
     *
     * @param event The player move event
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(@NotNull PlayerMoveEvent event) {
        // Only check on chunk boundary crosses
        if (event.getFrom().getChunk().equals(event.getTo().getChunk())) {
            return;
        }
        
        Player player = event.getPlayer();
        if (!config.isWorldEnabled(player.getWorld().getName())) {
            return;
        }
        
        // Check all chunks in view distance
        int viewDistance = Bukkit.getViewDistance();
        Chunk playerChunk = player.getLocation().getChunk();
        
        for (int dx = -viewDistance; dx <= viewDistance; dx++) {
            for (int dz = -viewDistance; dz <= viewDistance; dz++) {
                int chunkX = playerChunk.getX() + dx;
                int chunkZ = playerChunk.getZ() + dz;
                
                if (player.getWorld().isChunkLoaded(chunkX, chunkZ)) {
                    Chunk chunk = player.getWorld().getChunkAt(chunkX, chunkZ);
                    long chunkKey = getChunkKey(chunk);
                    
                    Set<Long> disguised = playerDisguisedChunks.computeIfAbsent(
                            player.getUniqueId(), k -> ConcurrentHashMap.newKeySet());
                    
                    if (!disguised.contains(chunkKey)) {
                        disguiseChunkForPlayer(player, chunk, chunkKey);
                    }
                }
            }
        }
    }

    /**
     * Disguises all ores in a chunk for a specific player.
     */
    private void disguiseChunkForPlayer(Player player, Chunk chunk, long chunkKey) {
        oreService.disguiseChunkOresForPlayer(player, chunk);
        
        Set<Long> disguised = playerDisguisedChunks.computeIfAbsent(
                player.getUniqueId(), k -> ConcurrentHashMap.newKeySet());
        disguised.add(chunkKey);
    }

    /**
     * Checks if a chunk is within player's view distance.
     */
    private boolean isChunkInViewDistance(Player player, Chunk chunk) {
        Chunk playerChunk = player.getLocation().getChunk();
        int viewDistance = Bukkit.getViewDistance();
        
        int dx = Math.abs(playerChunk.getX() - chunk.getX());
        int dz = Math.abs(playerChunk.getZ() - chunk.getZ());
        
        return dx <= viewDistance && dz <= viewDistance;
    }

    /**
     * Creates a unique key for a chunk.
     */
    private long getChunkKey(Chunk chunk) {
        return ((long) chunk.getX() << 32) | (chunk.getZ() & 0xFFFFFFFFL);
    }

    /**
     * Clears tracking data for a player.
     */
    public void clearPlayer(UUID playerId) {
        playerDisguisedChunks.remove(playerId);
    }

    /**
     * Called on player join to initialize disguises for loaded chunks.
     */
    public void onPlayerJoin(Player player) {
        if (!config.isWorldEnabled(player.getWorld().getName())) {
            return;
        }
        
        // Clear any old data
        playerDisguisedChunks.remove(player.getUniqueId());
        
        // Disguise all chunks in view distance with a delay
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            
            int viewDistance = Bukkit.getViewDistance();
            Chunk playerChunk = player.getLocation().getChunk();
            
            for (int dx = -viewDistance; dx <= viewDistance; dx++) {
                for (int dz = -viewDistance; dz <= viewDistance; dz++) {
                    int chunkX = playerChunk.getX() + dx;
                    int chunkZ = playerChunk.getZ() + dz;
                    
                    if (player.getWorld().isChunkLoaded(chunkX, chunkZ)) {
                        Chunk chunk = player.getWorld().getChunkAt(chunkX, chunkZ);
                        long chunkKey = getChunkKey(chunk);
                        disguiseChunkForPlayer(player, chunk, chunkKey);
                    }
                }
            }
        }, 5L); // Wait for chunks to be sent to client
    }
}
