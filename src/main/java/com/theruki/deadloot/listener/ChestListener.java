package com.theruki.deadloot.listener;

import com.theruki.deadloot.config.ConfigManager;
import com.theruki.deadloot.manager.LootChestManager;
import com.theruki.deadloot.model.LootChest;
import com.theruki.deadloot.util.LocationUtil;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;
import java.util.Map;

/**
 * Protects active loot chests from griefing and handles opening, protection timers, and auto-cleanup.
 */
public final class ChestListener implements Listener {

    private final ConfigManager config;
    private final LootChestManager chestManager;

    public ChestListener(ConfigManager config, LootChestManager chestManager) {
        this.config = config;
        this.chestManager = chestManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }

        LootChest chest = chestManager.getByLocation(block.getLocation());
        if (chest == null) {
            return;
        }

        Player player = event.getPlayer();
        long now = System.currentTimeMillis();

        if (chest.isProtected(now)
                && !player.getUniqueId().equals(chest.getOwnerId())
                && !player.hasPermission("deadloot.bypass")) {
            event.setCancelled(true);
            String remaining = LocationUtil.formatDuration(chest.getRemainingProtectionSeconds(now));
            player.sendMessage(config.message("chest-protected", Map.of(
                    "owner", chest.getOwnerName(),
                    "time", remaining
            )));
            return;
        }

        if (config.isOpenSoundEnabled() && block.getWorld() != null) {
            block.getWorld().playSound(
                    block.getLocation().add(0.5, 0.5, 0.5),
                    config.getOpenSound(),
                    config.getOpenSoundVolume(),
                    config.getOpenSoundPitch()
            );
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        Location loc = resolveHolderLocation(holder);
        if (loc == null) {
            return;
        }

        LootChest chest = chestManager.getByLocation(loc);
        if (chest == null) {
            return;
        }

        if (config.isRemoveWhenEmpty() && chestManager.isEmpty(chest)) {
            chestManager.removeChest(chest, false, true);
            if (event.getPlayer() instanceof Player player) {
                player.sendMessage(config.message("chest-emptied"));
            }
        } else {
            chestManager.updateItemCount(chest);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        LootChest chest = chestManager.getByLocation(event.getBlock().getLocation());
        if (chest == null) {
            return;
        }

        Player player = event.getPlayer();
        boolean isOwner = player.getUniqueId().equals(chest.getOwnerId());
        boolean canBypass = player.hasPermission("deadloot.bypass");

        if (canBypass || (isOwner && config.isOwnerCanBreak())) {
            event.setDropItems(false);
            chestManager.removeChest(chest, true, true);
            player.sendMessage(config.message("chest-broken-owner"));
            return;
        }

        if (config.isProtectFromGrief()) {
            event.setCancelled(true);
            player.sendMessage(config.message("chest-cannot-break"));
        } else {
            event.setDropItems(false);
            chestManager.removeChest(chest, true, true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (config.isProtectFromGrief()) {
            removeProtectedBlocks(event.blockList());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (config.isProtectFromGrief()) {
            removeProtectedBlocks(event.blockList());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (!config.isProtectFromGrief()) {
            return;
        }
        for (Block block : event.getBlocks()) {
            if (chestManager.getByLocation(block.getLocation()) != null) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (!config.isProtectFromGrief()) {
            return;
        }
        for (Block block : event.getBlocks()) {
            if (chestManager.getByLocation(block.getLocation()) != null) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHopperMove(InventoryMoveItemEvent event) {
        if (!config.isProtectFromGrief()) {
            return;
        }
        Location sourceLoc = resolveHolderLocation(event.getSource().getHolder());
        if (sourceLoc != null && chestManager.getByLocation(sourceLoc) != null) {
            event.setCancelled(true);
        }
    }

    private void removeProtectedBlocks(List<Block> blocks) {
        blocks.removeIf(block -> chestManager.getByLocation(block.getLocation()) != null);
    }

    private Location resolveHolderLocation(InventoryHolder holder) {
        if (holder instanceof Chest chest) {
            return chest.getLocation();
        }
        if (holder instanceof DoubleChest doubleChest) {
            return doubleChest.getLocation();
        }
        return null;
    }
}
