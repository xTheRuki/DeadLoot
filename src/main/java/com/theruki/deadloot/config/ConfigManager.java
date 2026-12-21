package com.theruki.deadloot.config;

import com.theruki.deadloot.DeadLootPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Loads and provides typed access to config.yml and messages.yml with MiniMessage formatting.
 */
public final class ConfigManager {

    private final DeadLootPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    private FileConfiguration messages;
    private String prefix;

    private boolean allowDoubleChest;
    private boolean removeWhenEmpty;
    private int expireSeconds;
    private boolean dropItemsOnExpire;
    private boolean protectFromGrief;
    private Set<String> disabledWorlds;

    private int ownerOnlySeconds;
    private boolean ownerCanBreak;

    private boolean hologramEnabled;
    private double hologramYOffset;
    private List<String> hologramLines;

    private boolean spawnSoundEnabled;
    private Sound spawnSound;
    private float spawnSoundVolume;
    private float spawnSoundPitch;

    private boolean openSoundEnabled;
    private Sound openSound;
    private float openSoundVolume;
    private float openSoundPitch;

    private boolean removeSoundEnabled;
    private Sound removeSound;
    private float removeSoundVolume;
    private float removeSoundPitch;

    private boolean particlesEnabled;
    private Particle particleType;
    private int particleCount;
    private int particleIntervalTicks;

    private boolean dropXpNormally;

    public ConfigManager(DeadLootPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        this.messages = YamlConfiguration.loadConfiguration(messagesFile);
        this.prefix = messages.getString("prefix", "<gold>DeadLoot</gold> <dark_gray>»</dark_gray> ");

        this.allowDoubleChest = config.getBoolean("chest.allow-double-chest", true);
        this.removeWhenEmpty = config.getBoolean("chest.remove-when-empty", true);
        this.expireSeconds = Math.max(0, config.getInt("chest.expire-seconds", 600));
        this.dropItemsOnExpire = config.getBoolean("chest.drop-items-on-expire", true);
        this.protectFromGrief = config.getBoolean("chest.protect-from-grief", true);
        this.disabledWorlds = new HashSet<>(config.getStringList("chest.disabled-worlds"));

        this.ownerOnlySeconds = Math.max(0, config.getInt("protection.owner-only-seconds", 60));
        this.ownerCanBreak = config.getBoolean("protection.owner-can-break", true);

        this.hologramEnabled = config.getBoolean("hologram.enabled", true);
        this.hologramYOffset = config.getDouble("hologram.y-offset", 1.45);
        this.hologramLines = config.getStringList("hologram.lines");

        this.spawnSoundEnabled = config.getBoolean("effects.spawn-sound.enabled", true);
        this.spawnSound = parseSound(config.getString("effects.spawn-sound.sound", "ENTITY_ENDER_CHEST_CLOSE"), Sound.ENTITY_ENDER_CHEST_CLOSE);
        this.spawnSoundVolume = (float) config.getDouble("effects.spawn-sound.volume", 0.9);
        this.spawnSoundPitch = (float) config.getDouble("effects.spawn-sound.pitch", 0.8);

        this.openSoundEnabled = config.getBoolean("effects.open-sound.enabled", true);
        this.openSound = parseSound(config.getString("effects.open-sound.sound", "BLOCK_CHEST_OPEN"), Sound.BLOCK_CHEST_OPEN);
        this.openSoundVolume = (float) config.getDouble("effects.open-sound.volume", 0.8);
        this.openSoundPitch = (float) config.getDouble("effects.open-sound.pitch", 1.0);

        this.removeSoundEnabled = config.getBoolean("effects.remove-sound.enabled", true);
        this.removeSound = parseSound(config.getString("effects.remove-sound.sound", "ENTITY_ITEM_PICKUP"), Sound.ENTITY_ITEM_PICKUP);
        this.removeSoundVolume = (float) config.getDouble("effects.remove-sound.volume", 0.7);
        this.removeSoundPitch = (float) config.getDouble("effects.remove-sound.pitch", 1.2);

        this.particlesEnabled = config.getBoolean("effects.particles.enabled", true);
        this.particleType = parseParticle(config.getString("effects.particles.type", "SOUL_FIRE_FLAME"), Particle.SOUL_FIRE_FLAME);
        this.particleCount = Math.max(1, config.getInt("effects.particles.count", 2));
        this.particleIntervalTicks = Math.max(5, config.getInt("effects.particles.interval-ticks", 20));

        this.dropXpNormally = config.getBoolean("experience.drop-normally", true);
    }

    public Component message(String key) {
        return miniMessage.deserialize(prefix + getRawMessage(key));
    }

    public Component message(String key, Map<String, String> placeholders) {
        String raw = prefix + getRawMessage(key);
        return format(raw, placeholders);
    }

    public Component messageNoPrefix(String key, Map<String, String> placeholders) {
        return format(getRawMessage(key), placeholders);
    }

    public Component format(String template, Map<String, String> placeholders) {
        String result = template;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return miniMessage.deserialize(result, TagResolver.empty());
    }

    public String getRawMessage(String key) {
        return messages.getString(key, "<red>Missing message: " + key + "</red>");
    }

    public Component parse(String text) {
        return miniMessage.deserialize(text);
    }

    public Component placeholderExample(String key, String value) {
        return miniMessage.deserialize("<" + key + ">", Placeholder.unparsed(key, value));
    }

    private Sound parseSound(String name, Sound fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        try {
            return Sound.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Invalid sound '" + name + "' in config.yml, using " + fallback.name());
            return fallback;
        }
    }

    private Particle parseParticle(String name, Particle fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        try {
            return Particle.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Invalid particle '" + name + "' in config.yml, using " + fallback.name());
            return fallback;
        }
    }

    public boolean isAllowDoubleChest() {
        return allowDoubleChest;
    }

    public boolean isRemoveWhenEmpty() {
        return removeWhenEmpty;
    }

    public int getExpireSeconds() {
        return expireSeconds;
    }

    public boolean isDropItemsOnExpire() {
        return dropItemsOnExpire;
    }

    public boolean isProtectFromGrief() {
        return protectFromGrief;
    }

    public boolean isWorldDisabled(String worldName) {
        return disabledWorlds.contains(worldName);
    }

    public int getOwnerOnlySeconds() {
        return ownerOnlySeconds;
    }

    public boolean isOwnerCanBreak() {
        return ownerCanBreak;
    }

    public boolean isHologramEnabled() {
        return hologramEnabled;
    }

    public double getHologramYOffset() {
        return hologramYOffset;
    }

    public List<String> getHologramLines() {
        return hologramLines;
    }

    public boolean isSpawnSoundEnabled() {
        return spawnSoundEnabled;
    }

    public Sound getSpawnSound() {
        return spawnSound;
    }

    public float getSpawnSoundVolume() {
        return spawnSoundVolume;
    }

    public float getSpawnSoundPitch() {
        return spawnSoundPitch;
    }

    public boolean isOpenSoundEnabled() {
        return openSoundEnabled;
    }

    public Sound getOpenSound() {
        return openSound;
    }

    public float getOpenSoundVolume() {
        return openSoundVolume;
    }

    public float getOpenSoundPitch() {
        return openSoundPitch;
    }

    public boolean isRemoveSoundEnabled() {
        return removeSoundEnabled;
    }

    public Sound getRemoveSound() {
        return removeSound;
    }

    public float getRemoveSoundVolume() {
        return removeSoundVolume;
    }

    public float getRemoveSoundPitch() {
        return removeSoundPitch;
    }

    public boolean isParticlesEnabled() {
        return particlesEnabled;
    }

    public Particle getParticleType() {
        return particleType;
    }

    public int getParticleCount() {
        return particleCount;
    }

    public int getParticleIntervalTicks() {
        return particleIntervalTicks;
    }

    public boolean isDropXpNormally() {
        return dropXpNormally;
    }
}
