package com.theruki.deadloot.util;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

/**
 * Utility helpers for finding safe chest placement locations and formatting durations.
 */
public final class LocationUtil {

    private static final BlockFace[] HORIZONTAL_FACES = {
            BlockFace.EAST, BlockFace.WEST, BlockFace.SOUTH, BlockFace.NORTH
    };

    private LocationUtil() {
    }

    /**
     * Finds a safe block location near the death location where a chest can be placed.
     */
    public static Location findSafeLocation(Location origin) {
        World world = origin.getWorld();
        if (world == null) {
            return null;
        }

        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight() - 1;

        int x = origin.getBlockX();
        int y = Math.max(minY + 1, Math.min(maxY, origin.getBlockY()));
        int z = origin.getBlockZ();

        Block start = world.getBlockAt(x, y, z);
        if (isReplaceable(start)) {
            return start.getLocation();
        }

        // Search upwards first
        for (int dy = 1; dy <= 16 && y + dy <= maxY; dy++) {
            Block candidate = world.getBlockAt(x, y + dy, z);
            if (isReplaceable(candidate)) {
                return candidate.getLocation();
            }
        }

        // Search small horizontal ring
        for (int radius = 1; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    Block candidate = world.getBlockAt(x + dx, y, z + dz);
                    if (isReplaceable(candidate)) {
                        return candidate.getLocation();
                    }
                }
            }
        }

        return start.getLocation();
    }

    /**
     * Finds an adjacent replaceable block for a double chest, or null if none is available.
     */
    public static Location findAdjacentLocation(Location primary) {
        Block block = primary.getBlock();
        for (BlockFace face : HORIZONTAL_FACES) {
            Block adjacent = block.getRelative(face);
            if (isReplaceable(adjacent)) {
                return adjacent.getLocation();
            }
        }
        return null;
    }

    public static boolean isReplaceable(Block block) {
        Material type = block.getType();
        return type.isAir()
                || type == Material.WATER
                || type == Material.LAVA
                || type == Material.SHORT_GRASS
                || type == Material.TALL_GRASS
                || type == Material.SNOW
                || type == Material.FERN
                || type == Material.LARGE_FERN
                || type == Material.DEAD_BUSH
                || type == Material.FIRE
                || type == Material.SOUL_FIRE;
    }

    public static String formatDuration(long totalSeconds) {
        if (totalSeconds < 0) {
            return "∞";
        }
        if (totalSeconds == 0) {
            return "0s";
        }
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder sb = new StringBuilder();
        if (hours > 0) {
            sb.append(hours).append("h ");
        }
        if (minutes > 0 || hours > 0) {
            sb.append(minutes).append("m ");
        }
        sb.append(seconds).append("s");
        return sb.toString().trim();
    }

    public static String toBlockKey(Location location) {
        if (location == null || location.getWorld() == null) {
            return "";
        }
        return location.getWorld().getName() + ":" + location.getBlockX() + ":" + location.getBlockY() + ":" + location.getBlockZ();
    }
}
