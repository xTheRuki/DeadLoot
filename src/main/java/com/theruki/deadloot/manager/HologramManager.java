package com.theruki.deadloot.manager;

import com.theruki.deadloot.config.ConfigManager;
import com.theruki.deadloot.model.LootChest;
import com.theruki.deadloot.util.LocationUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages native TextDisplay holograms floating above death loot chests.
 */
public final class HologramManager {

    private final ConfigManager config;

    public HologramManager(ConfigManager config) {
        this.config = config;
    }

    public UUID spawnOrUpdate(LootChest chest) {
        if (!config.isHologramEnabled()) {
            remove(chest.getHologramId());
            chest.setHologramId(null);
            return null;
        }

        Location base = chest.getHologramCenter();
        World world = base.getWorld();
        if (world == null) {
            return null;
        }

        Component text = buildComponent(chest);
        Location spawnLoc = base.add(0.0, config.getHologramYOffset(), 0.0);

        UUID existingId = chest.getHologramId();
        if (existingId != null) {
            Entity entity = Bukkit.getEntity(existingId);
            if (entity instanceof TextDisplay display && display.isValid()) {
                display.text(text);
                return display.getUniqueId();
            }
        }

        TextDisplay display = world.spawn(spawnLoc, TextDisplay.class, td -> {
            td.text(text);
            td.setBillboard(Display.Billboard.CENTER);
            td.setShadowed(true);
            td.setDefaultBackground(false);
            td.setBackgroundColor(Color.fromARGB(100, 0, 0, 0));
            td.setAlignment(TextDisplay.TextAlignment.CENTER);
            td.setSeeThrough(false);
            td.setPersistent(true);
            td.setViewRange(0.75f);
        });

        chest.setHologramId(display.getUniqueId());
        return display.getUniqueId();
    }

    public void remove(UUID hologramId) {
        if (hologramId == null) {
            return;
        }
        Entity entity = Bukkit.getEntity(hologramId);
        if (entity != null && entity.isValid()) {
            entity.remove();
        }
    }

    private Component buildComponent(LootChest chest) {
        long now = System.currentTimeMillis();
        String status;
        if (chest.isProtected(now)) {
            String remaining = LocationUtil.formatDuration(chest.getRemainingProtectionSeconds(now));
            status = config.getRawMessage("status-locked").replace("{time}", remaining);
        } else {
            status = config.getRawMessage("status-unlocked");
        }

        Map<String, String> placeholders = Map.of(
                "owner", chest.getOwnerName(),
                "items", String.valueOf(chest.getItemCount()),
                "status", status,
                "protection", LocationUtil.formatDuration(chest.getRemainingProtectionSeconds(now)),
                "expire", LocationUtil.formatDuration(chest.getRemainingExpireSeconds(now))
        );

        List<Component> lines = new ArrayList<>();
        for (String line : config.getHologramLines()) {
            lines.add(config.format(line, placeholders));
        }
        return Component.join(JoinConfiguration.newlines(), lines);
    }
}
