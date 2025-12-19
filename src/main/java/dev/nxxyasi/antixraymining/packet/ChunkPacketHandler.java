package dev.nxxyasi.antixraymining.packet;

import dev.nxxyasi.antixraymining.config.ConfigManager;
import io.papermc.paper.event.packet.PlayerChunkLoadEvent;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Listens for chunk load events and immediately sends ore disguises.
 * Uses Paper's PlayerChunkLoadEvent for reliable packet-level timing.
 *
 * @author nxxyasi
 */
public final class ChunkPacketHandler implements Listener {

    private final Plugin plugin;
    private final ConfigManager config;

    public ChunkPacketHandler(@NotNull Plugin plugin, @NotNull ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    /**
     * Registers this listener with the plugin.
     */
    public void register() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        plugin.getSLF4JLogger().info("Chunk packet handler registered (PlayerChunkLoadEvent)");
    }

    /**
     * Called when a chunk is sent to a player.
     * Immediately sends block changes to disguise ores.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChunkLoad(@NotNull PlayerChunkLoadEvent event) {
        Player player = event.getPlayer();
        Chunk chunk = event.getChunk();
        World world = chunk.getWorld();
        
        if (!config.isWorldEnabled(world.getName())) {
            return;
        }

        // Send disguises immediately - the event fires when chunk packet is sent
        sendChunkDisguises(player, chunk);
    }

    /**
     * Sends block changes to disguise all ores in a chunk.
     */
    private void sendChunkDisguises(@NotNull Player player, @NotNull Chunk chunk) {
        World world = chunk.getWorld();
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight();

        List<BlockChangeData> changes = new ArrayList<>();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = minY; y < maxY; y++) {
                    Block block = chunk.getBlock(x, y, z);
                    Material type = block.getType();

                    if (config.isHiddenOre(type)) {
                        Material disguise = config.getDisguiseFor(type);
                        changes.add(new BlockChangeData(block.getLocation(), disguise));
                    }
                }
            }
        }

        // Send all block changes
        for (BlockChangeData change : changes) {
            player.sendBlockChange(change.location, change.disguise.createBlockData());
        }

        if (config.isDebug() && !changes.isEmpty()) {
            plugin.getSLF4JLogger().info("Disguised {} ores in chunk [{},{}] for {}",
                    changes.size(), chunk.getX(), chunk.getZ(), player.getName());
        }
    }

    /**
     * Public method to disguise ores for a player in a specific chunk.
     */
    public void sendChunkDisguises(@NotNull Player player, int chunkX, int chunkZ) {
        World world = player.getWorld();
        if (!config.isWorldEnabled(world.getName())) return;
        if (!world.isChunkLoaded(chunkX, chunkZ)) return;

        Chunk chunk = world.getChunkAt(chunkX, chunkZ);
        sendChunkDisguises(player, chunk);
    }

    private record BlockChangeData(Location location, Material disguise) {
    }
}
