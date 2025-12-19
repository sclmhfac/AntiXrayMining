package dev.nxxyasi.antixraymining.model;

import org.bukkit.Location;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * Immutable record representing hidden ore data.
 *
 * @param location   The location of the ore block
 * @param realType   The actual ore type hidden under disguise
 * @param disguiseAs The block type used to disguise the ore
 * @author nxxyasi
 */
public record OreData(
        @NotNull Location location,
        @NotNull Material realType,
        @NotNull Material disguiseAs
) {
    /**
     * Creates a new OreData instance with validation.
     *
     * @param location   The location of the ore block
     * @param realType   The actual ore type
     * @param disguiseAs The disguise block type
     */
    public OreData {
        if (location == null) throw new IllegalArgumentException("Location cannot be null");
        if (realType == null) throw new IllegalArgumentException("Real type cannot be null");
        if (disguiseAs == null) throw new IllegalArgumentException("Disguise type cannot be null");
    }

    /**
     * Creates a location key for map storage.
     *
     * @return String key in format "world:x:y:z"
     */
    @NotNull
    public String toKey() {
        return toKey(location);
    }

    /**
     * Static method to create a location key.
     *
     * @param loc The location to convert
     * @return String key in format "world:x:y:z"
     */
    @NotNull
    public static String toKey(@NotNull Location loc) {
        return "%s:%d:%d:%d".formatted(
                loc.getWorld().getName(),
                loc.getBlockX(),
                loc.getBlockY(),
                loc.getBlockZ()
        );
    }
}
