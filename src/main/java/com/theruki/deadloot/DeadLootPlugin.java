package com.theruki.deadloot;

import com.theruki.deadloot.command.DeadLootCommand;
import com.theruki.deadloot.config.ConfigManager;
import com.theruki.deadloot.listener.ChestListener;
import com.theruki.deadloot.listener.DeathListener;
import com.theruki.deadloot.manager.HologramManager;
import com.theruki.deadloot.manager.LootChestManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main entry point for the DeadLoot Paper plugin.
 */
public final class DeadLootPlugin extends JavaPlugin {

    private ConfigManager configManager;
    private HologramManager hologramManager;
    private LootChestManager chestManager;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        this.hologramManager = new HologramManager(configManager);
        this.chestManager = new LootChestManager(this, configManager, hologramManager);
        this.chestManager.load();
        this.chestManager.startTasks();

        getServer().getPluginManager().registerEvents(new DeathListener(configManager, chestManager), this);
        getServer().getPluginManager().registerEvents(new ChestListener(configManager, chestManager), this);

        PluginCommand command = getCommand("deadloot");
        if (command != null) {
            DeadLootCommand executor = new DeadLootCommand(this, configManager, chestManager);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        getLogger().info("DeadLoot v" + getPluginMeta().getVersion() + " enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (chestManager != null) {
            chestManager.stopTasks();
            chestManager.save();
        }
        getLogger().info("DeadLoot disabled cleanly.");
    }

    public void reloadPlugin() {
        configManager.load();
        chestManager.startTasks();
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public HologramManager getHologramManager() {
        return hologramManager;
    }

    public LootChestManager getChestManager() {
        return chestManager;
    }
}
