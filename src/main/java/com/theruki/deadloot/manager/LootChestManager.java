package com.theruki.deadloot.manager;

import com.theruki.deadloot.DeadLootPlugin;
import com.theruki.deadloot.config.ConfigManager;
import com.theruki.deadloot.model.LootChest;
import com.theruki.deadloot.util.LocationUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.data.type.Chest.Type;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Core manager responsible for creating, tracking, updating, persisting, and removing loot chests.
 */
public final class LootChestManager {

    private final DeadLootPlugin plugin;
    private final ConfigManager config;
    private final HologramManager holograms;
    private final File dataFile;

    private final Map<Integer, LootChest> chestsById = new LinkedHashMap<>();
    private final Map<String, LootChest> chestsByBlockKey = new LinkedHashMap<>();
    private int nextId = 1;

    private BukkitTask tickTask;
    private BukkitTask particleTask;

    public LootChestManager(DeadLootPlugin plugin, ConfigManager config, HologramManager holograms) {
        this.plugin = plugin;
        this.config = config;
        this.holograms = holograms;
        this.dataFile = new File(plugin.getDataFolder(), "data.yml");
    }

    public void startTasks() {
        stopTasks();

        // Update holograms and handle expiration every second (20 ticks).
        this.tickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);

        // Ambient particles around active loot chests.
        if (config.isParticlesEnabled()) {
            long interval = config.getParticleIntervalTicks();
            this.particleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::spawnParticles, interval, interval);
        }
    }

    public void stopTasks() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        if (particleTask != null) {
            particleTask.cancel();
            particleTask = null;
        }
    }

    public LootChest createChest(Player player, List<ItemStack> drops) {
        List<ItemStack> validDrops = new ArrayList<>();
        for (ItemStack item : drops) {
            if (item != null && !item.getType().isAir()) {
                validDrops.add(item.clone());
            }
        }
        if (validDrops.isEmpty()) {
            return null;
        }

        Location primaryLoc = LocationUtil.findSafeLocation(player.getLocation());
        if (primaryLoc == null || primaryLoc.getWorld() == null) {
            return null;
        }

        boolean needsDouble = config.isAllowDoubleChest() && validDrops.size() > 27;
        Location secondaryLoc = needsDouble ? LocationUtil.findAdjacentLocation(primaryLoc) : null;

        Block primaryBlock = primaryLoc.getBlock();
        primaryBlock.setType(Material.CHEST, false);

        if (secondaryLoc != null) {
            Block secondaryBlock = secondaryLoc.getBlock();
            secondaryBlock.setType(Material.CHEST, false);
            pairDoubleChest(primaryBlock, secondaryBlock);
        }

        Inventory inventory = getChestInventory(primaryBlock);
        if (inventory != null) {
            for (ItemStack item : validDrops) {
                Map<Integer, ItemStack> overflow = inventory.addItem(item);
                for (ItemStack leftover : overflow.values()) {
                    primaryLoc.getWorld().dropItemNaturally(primaryLoc.clone().add(0.5, 0.8, 0.5), leftover);
                }
            }
        }

        long now = System.currentTimeMillis();
        long unlockAt = config.getOwnerOnlySeconds() > 0
                ? now + (config.getOwnerOnlySeconds() * 1000L)
                : 0L;
        long expireAt = config.getExpireSeconds() > 0
                ? now + (config.getExpireSeconds() * 1000L)
                : 0L;

        int id = nextId++;
        int itemCount = countItems(inventory);

        LootChest chest = new LootChest(
                id,
                player.getUniqueId(),
                player.getName(),
                primaryLoc,
                secondaryLoc,
                now,
                unlockAt,
                expireAt,
                null,
                itemCount
        );

        register(chest);
        holograms.spawnOrUpdate(chest);

        if (config.isSpawnSoundEnabled()) {
            primaryLoc.getWorld().playSound(
                    primaryLoc.clone().add(0.5, 0.5, 0.5),
                    config.getSpawnSound(),
                    config.getSpawnSoundVolume(),
                    config.getSpawnSoundPitch()
            );
        }

        save();
        return chest;
    }

    public LootChest getByLocation(Location location) {
        if (location == null) {
            return null;
        }
        return chestsByBlockKey.get(LocationUtil.toBlockKey(location));
    }

    public LootChest getById(int id) {
        return chestsById.get(id);
    }

    public Collection<LootChest> getAll() {
        List<LootChest> list = new ArrayList<>(chestsById.values());
        list.sort(Comparator.comparingInt(LootChest::getId));
        return Collections.unmodifiableList(list);
    }

    public void updateItemCount(LootChest chest) {
        Inventory inventory = getChestInventory(chest.getPrimaryLocation().getBlock());
        int count = countItems(inventory);
        chest.setItemCount(count);
        holograms.spawnOrUpdate(chest);
    }

    public boolean isEmpty(LootChest chest) {
        Inventory inventory = getChestInventory(chest.getPrimaryLocation().getBlock());
        return countItems(inventory) == 0;
    }

    public void removeChest(LootChest chest, boolean dropItems, boolean playSound) {
        if (chest == null) {
            return;
        }

        unregister(chest);
        holograms.remove(chest.getHologramId());

        Location primary = chest.getPrimaryLocation();
        World world = primary.getWorld();

        if (world != null) {
            Block primaryBlock = primary.getBlock();
            if (primaryBlock.getState() instanceof Chest chestState) {
                Inventory inv = chestState.getInventory();
                if (dropItems) {
                    Location dropLoc = primary.clone().add(0.5, 0.5, 0.5);
                    for (ItemStack item : inv.getContents()) {
                        if (item != null && !item.getType().isAir()) {
                            world.dropItemNaturally(dropLoc, item);
                        }
                    }
                }
                inv.clear();
            }

            if (primaryBlock.getType() == Material.CHEST) {
                primaryBlock.setType(Material.AIR, false);
            }

            Location secondary = chest.getSecondaryLocation();
            if (secondary != null && secondary.getBlock().getType() == Material.CHEST) {
                secondary.getBlock().setType(Material.AIR, false);
            }

            if (playSound && config.isRemoveSoundEnabled()) {
                world.playSound(
                        primary.clone().add(0.5, 0.5, 0.5),
                        config.getRemoveSound(),
                        config.getRemoveSoundVolume(),
                        config.getRemoveSoundPitch()
                );
            }
        }

        save();
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("next-id", nextId);

        for (LootChest chest : chestsById.values()) {
            String path = "chests." + chest.getId();
            yaml.set(path + ".owner-id", chest.getOwnerId().toString());
            yaml.set(path + ".owner-name", chest.getOwnerName());
            yaml.set(path + ".primary", serializeLocation(chest.getPrimaryLocation()));
            if (chest.getSecondaryLocation() != null) {
                yaml.set(path + ".secondary", serializeLocation(chest.getSecondaryLocation()));
            }
            yaml.set(path + ".created-at", chest.getCreatedAtMillis());
            yaml.set(path + ".unlock-at", chest.getUnlockAtMillis());
            yaml.set(path + ".expire-at", chest.getExpireAtMillis());
            if (chest.getHologramId() != null) {
                yaml.set(path + ".hologram-id", chest.getHologramId().toString());
            }
            yaml.set(path + ".item-count", chest.getItemCount());
        }

        try {
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }
            yaml.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().severe("Failed to save data.yml: " + ex.getMessage());
        }
    }

    public void load() {
        chestsById.clear();
        chestsByBlockKey.clear();

        if (!dataFile.exists()) {
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(dataFile);
        this.nextId = yaml.getInt("next-id", 1);

        ConfigurationSection section = yaml.getConfigurationSection("chests");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection entry = section.getConfigurationSection(key);
            if (entry == null) {
                continue;
            }
            try {
                int id = Integer.parseInt(key);
                UUID ownerId = UUID.fromString(entry.getString("owner-id", ""));
                String ownerName = entry.getString("owner-name", "Unknown");
                Location primary = deserializeLocation(entry.getString("primary"));
                Location secondary = deserializeLocation(entry.getString("secondary"));
                if (primary == null || primary.getWorld() == null) {
                    continue;
                }
                long createdAt = entry.getLong("created-at", System.currentTimeMillis());
                long unlockAt = entry.getLong("unlock-at", 0L);
                long expireAt = entry.getLong("expire-at", 0L);
                String holoStr = entry.getString("hologram-id");
                UUID holoId = holoStr != null ? UUID.fromString(holoStr) : null;
                int itemCount = entry.getInt("item-count", 0);

                LootChest chest = new LootChest(id, ownerId, ownerName, primary, secondary, createdAt, unlockAt, expireAt, holoId, itemCount);
                register(chest);
                holograms.spawnOrUpdate(chest);
            } catch (Exception ex) {
                plugin.getLogger().warning("Skipping invalid loot chest entry #" + key + ": " + ex.getMessage());
            }
        }
    }

    private void tick() {
        if (chestsById.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        List<LootChest> expired = new ArrayList<>();

        for (LootChest chest : chestsById.values()) {
            if (chest.isExpired(now)) {
                expired.add(chest);
                continue;
            }
            if (chest.getPrimaryLocation().getWorld() != null
                    && chest.getPrimaryLocation().getWorld().isChunkLoaded(
                    chest.getPrimaryLocation().getBlockX() >> 4,
                    chest.getPrimaryLocation().getBlockZ() >> 4
            )) {
                updateItemCount(chest);
            }
        }

        for (LootChest chest : expired) {
            removeChest(chest, config.isDropItemsOnExpire(), true);
            Player owner = Bukkit.getPlayer(chest.getOwnerId());
            if (owner != null) {
                owner.sendMessage(config.message("chest-expired", Map.of("owner", chest.getOwnerName())));
            }
        }
    }

    private void spawnParticles() {
        if (chestsById.isEmpty()) {
            return;
        }
        for (LootChest chest : chestsById.values()) {
            Location center = chest.getHologramCenter();
            World world = center.getWorld();
            if (world == null) {
                continue;
            }
            if (!world.isChunkLoaded(center.getBlockX() >> 4, center.getBlockZ() >> 4)) {
                continue;
            }
            world.spawnParticle(
                    config.getParticleType(),
                    center.add(0.0, 0.75, 0.0),
                    config.getParticleCount(),
                    0.35, 0.25, 0.35, 0.01
            );
        }
    }

    private void register(LootChest chest) {
        chestsById.put(chest.getId(), chest);
        chestsByBlockKey.put(LocationUtil.toBlockKey(chest.getPrimaryLocation()), chest);
        if (chest.getSecondaryLocation() != null) {
            chestsByBlockKey.put(LocationUtil.toBlockKey(chest.getSecondaryLocation()), chest);
        }
    }

    private void unregister(LootChest chest) {
        chestsById.remove(chest.getId());
        chestsByBlockKey.remove(LocationUtil.toBlockKey(chest.getPrimaryLocation()));
        if (chest.getSecondaryLocation() != null) {
            chestsByBlockKey.remove(LocationUtil.toBlockKey(chest.getSecondaryLocation()));
        }
    }

    private Inventory getChestInventory(Block block) {
        BlockState state = block.getState();
        if (state instanceof Chest chest) {
            return chest.getInventory();
        }
        return null;
    }

    private int countItems(Inventory inventory) {
        if (inventory == null) {
            return 0;
        }
        int count = 0;
        for (ItemStack item : inventory.getContents()) {
            if (item != null && !item.getType().isAir()) {
                count++;
            }
        }
        return count;
    }

    private void pairDoubleChest(Block primary, Block secondary) {
        if (!(primary.getBlockData() instanceof org.bukkit.block.data.type.Chest primaryData)
                || !(secondary.getBlockData() instanceof org.bukkit.block.data.type.Chest secondaryData)) {
            return;
        }

        BlockFace facing = BlockFace.NORTH;
        int dx = secondary.getX() - primary.getX();
        int dz = secondary.getZ() - primary.getZ();

        if (dx == 1) {
            facing = BlockFace.NORTH;
            primaryData.setType(Type.LEFT);
            secondaryData.setType(Type.RIGHT);
        } else if (dx == -1) {
            facing = BlockFace.NORTH;
            primaryData.setType(Type.RIGHT);
            secondaryData.setType(Type.LEFT);
        } else if (dz == 1) {
            facing = BlockFace.EAST;
            primaryData.setType(Type.LEFT);
            secondaryData.setType(Type.RIGHT);
        } else if (dz == -1) {
            facing = BlockFace.EAST;
            primaryData.setType(Type.RIGHT);
            secondaryData.setType(Type.LEFT);
        }

        primaryData.setFacing(facing);
        secondaryData.setFacing(facing);
        primary.setBlockData(primaryData, false);
        secondary.setBlockData(secondaryData, false);
    }

    private String serializeLocation(Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return null;
        }
        return loc.getWorld().getName() + "," + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
    }

    private Location deserializeLocation(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String[] parts = raw.split(",");
        if (parts.length != 4) {
            return null;
        }
        World world = Bukkit.getWorld(parts[0]);
        if (world == null) {
            return null;
        }
        return new Location(world, Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
    }
}
