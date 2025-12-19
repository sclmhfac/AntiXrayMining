package dev.nxxyasi.antixraymining.listener;

import dev.nxxyasi.antixraymining.config.ConfigManager;
import dev.nxxyasi.antixraymining.service.OreRevealService;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Handles block break and place events for ore tracking.
 *
 * @author nxxyasi
 */
public final class BlockListener implements Listener {

    private final ConfigManager config;
    private final OreRevealService oreService;

    /**
     * Creates a new BlockListener.
     *
     * @param config     The configuration manager
     * @param oreService The ore reveal service
     */
    public BlockListener(@NotNull ConfigManager config, @NotNull OreRevealService oreService) {
        this.config = config;
        this.oreService = oreService;
    }

    /**
     * Handles ore being mined - removes from tracking.
     *
     * @param event The block break event
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(@NotNull BlockBreakEvent event) {
        Block block = event.getBlock();
        
        if (config.isHiddenOre(block.getType())) {
            oreService.unregisterOre(block.getLocation());
        }
    }

    /**
     * Handles ore being placed - adds to tracking.
     * This handles cases where players place ores (creative mode, etc).
     *
     * @param event The block place event
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(@NotNull BlockPlaceEvent event) {
        Block block = event.getBlock();
        Material type = block.getType();
        
        if (config.isHiddenOre(type) && config.isWorldEnabled(block.getWorld().getName())) {
            oreService.registerOre(block.getLocation(), type);
        }
    }
}
