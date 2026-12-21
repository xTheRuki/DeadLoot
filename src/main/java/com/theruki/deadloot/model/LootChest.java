package com.theruki.deadloot.model;

import org.bukkit.Location;

import java.util.UUID;

/**
 * Represents an active death loot chest tracked by DeadLoot.
 */
public final class LootChest {

    private final int id;
    private final UUID ownerId;
    private final String ownerName;
    private final Location primaryLocation;
    private final Location secondaryLocation;
    private final long createdAtMillis;
    private final long unlockAtMillis;
    private final long expireAtMillis;
    private UUID hologramId;
    private int itemCount;

    public LootChest(
            int id,
            UUID ownerId,
            String ownerName,
            Location primaryLocation,
            Location secondaryLocation,
            long createdAtMillis,
            long unlockAtMillis,
            long expireAtMillis,
            UUID hologramId,
            int itemCount
    ) {
        this.id = id;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.primaryLocation = primaryLocation.clone();
        this.secondaryLocation = secondaryLocation != null ? secondaryLocation.clone() : null;
        this.createdAtMillis = createdAtMillis;
        this.unlockAtMillis = unlockAtMillis;
        this.expireAtMillis = expireAtMillis;
        this.hologramId = hologramId;
        this.itemCount = itemCount;
    }

    public int getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public Location getPrimaryLocation() {
        return primaryLocation.clone();
    }

    public Location getSecondaryLocation() {
        return secondaryLocation != null ? secondaryLocation.clone() : null;
    }

    public boolean isDoubleChest() {
        return secondaryLocation != null;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public long getUnlockAtMillis() {
        return unlockAtMillis;
    }

    public long getExpireAtMillis() {
        return expireAtMillis;
    }

    public UUID getHologramId() {
        return hologramId;
    }

    public void setHologramId(UUID hologramId) {
        this.hologramId = hologramId;
    }

    public int getItemCount() {
        return itemCount;
    }

    public void setItemCount(int itemCount) {
        this.itemCount = Math.max(0, itemCount);
    }

    public boolean isProtected(long nowMillis) {
        return unlockAtMillis > nowMillis;
    }

    public boolean isExpired(long nowMillis) {
        return expireAtMillis > 0L && nowMillis >= expireAtMillis;
    }

    public long getRemainingProtectionSeconds(long nowMillis) {
        if (!isProtected(nowMillis)) {
            return 0L;
        }
        return Math.max(0L, (unlockAtMillis - nowMillis + 999L) / 1000L);
    }

    public long getRemainingExpireSeconds(long nowMillis) {
        if (expireAtMillis <= 0L) {
            return -1L;
        }
        return Math.max(0L, (expireAtMillis - nowMillis + 999L) / 1000L);
    }

    public Location getHologramCenter() {
        if (secondaryLocation == null) {
            return primaryLocation.clone().add(0.5, 0.0, 0.5);
        }
        double x = (primaryLocation.getBlockX() + secondaryLocation.getBlockX()) / 2.0 + 0.5;
        double y = primaryLocation.getBlockY();
        double z = (primaryLocation.getBlockZ() + secondaryLocation.getBlockZ()) / 2.0 + 0.5;
        return new Location(primaryLocation.getWorld(), x, y, z);
    }

    public boolean occupies(Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }
        if (matchesBlock(primaryLocation, location)) {
            return true;
        }
        return secondaryLocation != null && matchesBlock(secondaryLocation, location);
    }

    private static boolean matchesBlock(Location a, Location b) {
        return a.getWorld() != null
                && a.getWorld().equals(b.getWorld())
                && a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }
}
