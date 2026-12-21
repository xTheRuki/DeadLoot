package com.theruki.deadloot.listener;

import com.theruki.deadloot.config.ConfigManager;
import com.theruki.deadloot.manager.LootChestManager;
import com.theruki.deadloot.model.LootChest;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Listens for player deaths and stores their dropped items inside a loot chest.
 */
public final class DeathListener implements Listener {

    private final ConfigManager config;
    private final LootChestManager chestManager;

    public DeathListener(ConfigManager config, LootChestManager chestManager) {
        this.config = config;
        this.chestManager = chestManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        if (!player.hasPermission("deadloot.use")) {
            return;
        }
        if (config.isWorldDisabled(player.getWorld().getName())) {
            return;
        }
        if (event.getKeepInventory()) {
            return;
        }

        List<ItemStack> drops = new ArrayList<>(event.getDrops());
        if (drops.isEmpty()) {
            return;
        }

        LootChest chest = chestManager.createChest(player, drops);
        if (chest == null) {
            return;
        }

        event.getDrops().clear();
        if (!config.isDropXpNormally()) {
            event.setDroppedExp(0);
        }

        Location loc = chest.getPrimaryLocation();
        player.sendMessage(config.message("chest-created", Map.of(
                "x", String.valueOf(loc.getBlockX()),
                "y", String.valueOf(loc.getBlockY()),
                "z", String.valueOf(loc.getBlockZ()),
                "world", loc.getWorld() != null ? loc.getWorld().getName() : "world"
        )));
    }
}
