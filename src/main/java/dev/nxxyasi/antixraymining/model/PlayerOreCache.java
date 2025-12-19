package dev.nxxyasi.antixraymining.model;

import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which ores are currently revealed to a specific player.
 *
 * @param playerId     The UUID of the player
 * @param revealedOres Set of ore location keys that are currently visible to this player
 * @author nxxyasi
 */
public record PlayerOreCache(
        @NotNull UUID playerId,
        @NotNull Set<String> revealedOres
) {
    /**
     * Creates a new PlayerOreCache with thread-safe set.
     *
     * @param playerId The player's UUID
     */
    public PlayerOreCache(@NotNull UUID playerId) {
        this(playerId, ConcurrentHashMap.newKeySet());
    }

    /**
     * Checks if an ore is currently revealed to this player.
     *
     * @param oreKey The ore location key
     * @return true if the ore is revealed
     */
    public boolean isRevealed(@NotNull String oreKey) {
        return revealedOres.contains(oreKey);
    }

    /**
     * Marks an ore as revealed.
     *
     * @param oreKey The ore location key
     * @return true if the ore was newly revealed
     */
    public boolean reveal(@NotNull String oreKey) {
        return revealedOres.add(oreKey);
    }

    /**
     * Marks an ore as hidden again.
     *
     * @param oreKey The ore location key
     * @return true if the ore was previously revealed
     */
    public boolean hide(@NotNull String oreKey) {
        return revealedOres.remove(oreKey);
    }

    /**
     * Clears all revealed ores for this player.
     */
    public void clearAll() {
        revealedOres.clear();
    }
}
