package com.theruki.deadloot.command;

import com.theruki.deadloot.DeadLootPlugin;
import com.theruki.deadloot.config.ConfigManager;
import com.theruki.deadloot.manager.LootChestManager;
import com.theruki.deadloot.model.LootChest;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Handles /deadloot (aliases: /dl, /loot) commands and tab completion.
 */
public final class DeadLootCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("reload", "list", "tp", "remove");

    private final DeadLootPlugin plugin;
    private final ConfigManager config;
    private final LootChestManager chestManager;

    public DeadLootCommand(DeadLootPlugin plugin, ConfigManager config, LootChestManager chestManager) {
        this.plugin = plugin;
        this.config = config;
        this.chestManager = chestManager;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length == 0) {
            sender.sendMessage(config.message("command-usage"));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> handleReload(sender);
            case "list" -> handleList(sender);
            case "tp" -> handleTeleport(sender, args);
            case "remove" -> handleRemove(sender, args);
            default -> sender.sendMessage(config.message("command-usage"));
        }
        return true;
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("deadloot.reload")) {
            sender.sendMessage(config.message("command-no-permission"));
            return;
        }
        plugin.reloadPlugin();
        sender.sendMessage(config.message("command-reload"));
    }

    private void handleList(CommandSender sender) {
        if (!sender.hasPermission("deadloot.list")) {
            sender.sendMessage(config.message("command-no-permission"));
            return;
        }
        Collection<LootChest> all = chestManager.getAll();
        if (all.isEmpty()) {
            sender.sendMessage(config.message("command-list-empty"));
            return;
        }

        sender.sendMessage(config.messageNoPrefix("command-list-header", Map.of(
                "count", String.valueOf(all.size())
        )));
        for (LootChest chest : all) {
            Location loc = chest.getPrimaryLocation();
            sender.sendMessage(config.messageNoPrefix("command-list-entry", Map.of(
                    "id", String.valueOf(chest.getId()),
                    "owner", chest.getOwnerName(),
                    "world", loc.getWorld() != null ? loc.getWorld().getName() : "world",
                    "x", String.valueOf(loc.getBlockX()),
                    "y", String.valueOf(loc.getBlockY()),
                    "z", String.valueOf(loc.getBlockZ()),
                    "items", String.valueOf(chest.getItemCount())
            )));
        }
    }

    private void handleTeleport(CommandSender sender, String[] args) {
        if (!sender.hasPermission("deadloot.tp")) {
            sender.sendMessage(config.message("command-no-permission"));
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(config.message("command-player-only"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(config.message("command-usage"));
            return;
        }

        LootChest chest = findChestByArg(sender, args[1]);
        if (chest == null) {
            return;
        }
        Location target = chest.getPrimaryLocation().clone().add(0.5, 1.0, 0.5);
        player.teleport(target);
        player.sendMessage(config.message("command-tp-success", Map.of("id", String.valueOf(chest.getId()))));
    }

    private void handleRemove(CommandSender sender, String[] args) {
        if (!sender.hasPermission("deadloot.remove")) {
            sender.sendMessage(config.message("command-no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(config.message("command-usage"));
            return;
        }

        LootChest chest = findChestByArg(sender, args[1]);
        if (chest == null) {
            return;
        }
        chestManager.removeChest(chest, true, true);
        sender.sendMessage(config.message("command-remove-success", Map.of("id", String.valueOf(chest.getId()))));
    }

    private LootChest findChestByArg(CommandSender sender, String arg) {
        int id;
        try {
            id = Integer.parseInt(arg);
        } catch (NumberFormatException ex) {
            sender.sendMessage(config.message("chest-not-found", Map.of("id", arg)));
            return null;
        }
        LootChest chest = chestManager.getById(id);
        if (chest == null) {
            sender.sendMessage(config.message("chest-not-found", Map.of("id", arg)));
        }
        return chest;
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> matches = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(prefix) && sender.hasPermission("deadloot." + sub)) {
                    matches.add(sub);
                }
            }
            return matches;
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("tp") || args[0].equalsIgnoreCase("remove"))) {
            String prefix = args[1];
            List<String> ids = new ArrayList<>();
            for (LootChest chest : chestManager.getAll()) {
                String idStr = String.valueOf(chest.getId());
                if (idStr.startsWith(prefix)) {
                    ids.add(idStr);
                }
            }
            return ids;
        }

        return List.of();
    }
}
