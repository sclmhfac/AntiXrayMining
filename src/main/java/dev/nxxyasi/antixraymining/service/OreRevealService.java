package dev.nxxyasi.antixraymining.service;

import dev.nxxyasi.antixraymining.config.ConfigManager;
import dev.nxxyasi.antixraymining.model.OreData;
import dev.nxxyasi.antixraymining.model.PlayerOreCache;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core service managing ore visibility for players.
 * Handles ore disguising, revealing, and per-player state tracking.
 *
 * @author nxxyasi
 */
public final class OreRevealService {

    private final Plugin plugin;
    private final ConfigManager config;
    private final Logger logger;

    // Stores ores by chunk key for fast chunk-based operations
    // chunkKey -> (oreLocationKey -> OreData)
    private final Map<Long, Map<String, OreData>> oresByChunk;

    // Per-player cache of revealed ores
    private final Map<UUID, PlayerOreCache> playerCaches;

    /**
     * Creates a new OreRevealService.
     *
     * @param plugin The plugin instance
     * @param config The configuration manager
     */
    public OreRevealService(@NotNull Plugin plugin, @NotNull ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
        this.logger = plugin.getSLF4JLogger();
        this.oresByChunk = new ConcurrentHashMap<>();
        this.playerCaches = new ConcurrentHashMap<>();
    }

    /**
     * Creates a chunk key from coordinates.
     */
    private long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    /**
     * Creates a chunk key from a location.
     */
    private long chunkKey(@NotNull Location loc) {
        return chunkKey(loc.getBlockX() >> 4, loc.getBlockZ() >> 4);
    }

    /**
     * Scans a chunk for ores and registers them for tracking.
     *
     * @param chunk The chunk to scan
     */
    public void scanChunk(@NotNull Chunk chunk) {
        if (!config.isWorldEnabled(chunk.getWorld().getName())) {
            return;
        }

        World world = chunk.getWorld();
        long chunkKey = chunkKey(chunk.getX(), chunk.getZ());

        // Get or create map for this chunk
        Map<String, OreData> chunkOres = oresByChunk.computeIfAbsent(chunkKey, k -> new ConcurrentHashMap<>());

        // Scan chunk from bedrock to build limit
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = minY; y < maxY; y++) {
                    Block block = chunk.getBlock(x, y, z);
                    Material type = block.getType();

                    if (config.isHiddenOre(type)) {
                        Location loc = block.getLocation();
                        Material disguise = config.getDisguiseFor(type);
                        OreData ore = new OreData(loc, type, disguise);
                        chunkOres.put(ore.toKey(), ore);
                    }
                }
            }
        }

        if (config.isDebug()) {
            logger.info("Scanned chunk [{}, {}] in {}, found {} ores",
                    chunk.getX(), chunk.getZ(), world.getName(), chunkOres.size());
        }
    }

    /**
     * Registers an ore for tracking.
     *
     * @param location The ore location
     * @param type     The ore type
     */
    public void registerOre(@NotNull Location location, @NotNull Material type) {
        long chunkKey = chunkKey(location);
        Material disguise = config.getDisguiseFor(type);
        OreData ore = new OreData(location, type, disguise);

        oresByChunk.computeIfAbsent(chunkKey, k -> new ConcurrentHashMap<>())
                .put(ore.toKey(), ore);
    }

    /**
     * Unregisters an ore (when mined).
     *
     * @param location The ore location
     */
    public void unregisterOre(@NotNull Location location) {
        long chunkKey = chunkKey(location);
        String oreKey = OreData.toKey(location);

        Map<String, OreData> chunkOres = oresByChunk.get(chunkKey);
        if (chunkOres != null) {
            chunkOres.remove(oreKey);
        }

        // Also remove from all player caches
        playerCaches.values().forEach(cache -> cache.hide(oreKey));
    }

    /**
     * Removes all ores in a chunk from tracking.
     * Optimized: O(1) instead of iterating all ores.
     *
     * @param chunk The chunk being unloaded
     */
    public void unloadChunk(@NotNull Chunk chunk) {
        long chunkKey = chunkKey(chunk.getX(), chunk.getZ());
        oresByChunk.remove(chunkKey);
    }

    /**
     * Updates ore visibility for a player based on their position.
     *
     * @param player The player to update
     */
    public void updatePlayerView(@NotNull Player player) {
        if (!config.isWorldEnabled(player.getWorld().getName())) {
            return;
        }

        UUID playerId = player.getUniqueId();
        PlayerOreCache cache = playerCaches.computeIfAbsent(playerId, PlayerOreCache::new);
        Location playerLoc = player.getLocation();
        int distanceSquared = config.getRevealDistanceSquared();
        World playerWorld = playerLoc.getWorld();

        // Only check chunks near the player
        int playerChunkX = playerLoc.getBlockX() >> 4;
        int playerChunkZ = playerLoc.getBlockZ() >> 4;
        int chunkRadius = (config.getRevealDistance() >> 4) + 1;

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                long chunkKey = chunkKey(playerChunkX + dx, playerChunkZ + dz);
                Map<String, OreData> chunkOres = oresByChunk.get(chunkKey);

                if (chunkOres == null) continue;

                for (OreData ore : chunkOres.values()) {
                    // Skip ores in different worlds
                    if (!ore.location().getWorld().equals(playerWorld)) {
                        continue;
                    }

                    String oreKey = ore.toKey();
                    double distSq = ore.location().distanceSquared(playerLoc);
                    boolean inRange = distSq <= distanceSquared;
                    boolean isRevealed = cache.isRevealed(oreKey);

                    if (inRange && !isRevealed) {
                        // Reveal ore to player
                        player.sendBlockChange(ore.location(), ore.realType().createBlockData());
                        cache.reveal(oreKey);

                        if (config.isDebug()) {
                            logger.info("Revealed {} to {} at distance {}",
                                    ore.realType(), player.getName(), Math.sqrt(distSq));
                        }
                    } else if (!inRange && isRevealed) {
                        // Hide ore from player again
                        player.sendBlockChange(ore.location(), ore.disguiseAs().createBlockData());
                        cache.hide(oreKey);

                        if (config.isDebug()) {
                            logger.info("Hidden {} from {} at distance {}",
                                    ore.realType(), player.getName(), Math.sqrt(distSq));
                        }
                    }
                }
            }
        }
    }

    /**
     * Sends initial disguised state for all ores in range of player.
     *
     * @param player The player
     */
    public void disguiseOresForPlayer(@NotNull Player player) {
        if (!config.isWorldEnabled(player.getWorld().getName())) {
            return;
        }

        World world = player.getWorld();

        for (Map<String, OreData> chunkOres : oresByChunk.values()) {
            for (OreData ore : chunkOres.values()) {
                if (ore.location().getWorld().equals(world)) {
                    player.sendBlockChange(ore.location(), ore.disguiseAs().createBlockData());
                }
            }
        }
    }

    /**
     * Disguises all ores in a specific chunk for a player.
     *
     * @param player The player
     * @param chunk  The chunk to disguise
     */
    public void disguiseChunkOresForPlayer(@NotNull Player player, @NotNull Chunk chunk) {
        if (!config.isWorldEnabled(chunk.getWorld().getName())) {
            return;
        }

        long chunkKey = chunkKey(chunk.getX(), chunk.getZ());
        Map<String, OreData> chunkOres = oresByChunk.get(chunkKey);

        if (chunkOres == null) return;

        for (OreData ore : chunkOres.values()) {
            player.sendBlockChange(ore.location(), ore.disguiseAs().createBlockData());
        }
    }

    /**
     * Called when a player joins - initializes their cache.
     *
     * @param player The player
     */
    public void onPlayerJoin(@NotNull Player player) {
        playerCaches.put(player.getUniqueId(), new PlayerOreCache(player.getUniqueId()));
    }

    /**
     * Called when a player leaves - cleans up their cache.
     *
     * @param player The player
     */
    public void onPlayerQuit(@NotNull Player player) {
        playerCaches.remove(player.getUniqueId());
    }

    /**
     * Gets ore data at a location.
     *
     * @param location The location
     * @return Optional containing ore data if tracked
     */
    @NotNull
    public Optional<OreData> getOreAt(@NotNull Location location) {
        long chunkKey = chunkKey(location);
        Map<String, OreData> chunkOres = oresByChunk.get(chunkKey);

        if (chunkOres == null) return Optional.empty();

        return Optional.ofNullable(chunkOres.get(OreData.toKey(location)));
    }

    /**
     * Clears all tracked data.
     */
    public void clearAll() {
        oresByChunk.clear();
        playerCaches.clear();
    }

    /**
     * Gets the count of tracked ores.
     *
     * @return Number of tracked ores
     */
    public int getTrackedOreCount() {
        return oresByChunk.values().stream()
                .mapToInt(Map::size)
                .sum();
    }

    /**
     * Gets the count of active player caches.
     *
     * @return Number of player caches
     */
    public int getPlayerCacheCount() {
        return playerCaches.size();
    }
}
