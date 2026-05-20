package com.lifesteal.plugin.managers;

import com.lifesteal.plugin.LifestealPlugin;
import com.lifesteal.plugin.data.PlayerData;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Persists player heart/ban data to plugins/Lifesteal/playerdata/<uuid>.yml
 */
public class PlayerDataManager {

    private final LifestealPlugin plugin;
    private final File dataFolder;
    /** In-memory cache: UUID → PlayerData */
    private final Map<UUID, PlayerData> cache = new HashMap<>();

    public PlayerDataManager(LifestealPlugin plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "playerdata");
        if (!dataFolder.exists()) dataFolder.mkdirs();
    }

    // ── Load / Get ────────────────────────────────────────────────────────────

    public PlayerData get(UUID uuid, String playerName) {
        if (cache.containsKey(uuid)) return cache.get(uuid);
        PlayerData data = load(uuid, playerName);
        cache.put(uuid, data);
        return data;
    }

    private PlayerData load(UUID uuid, String playerName) {
        File file = fileFor(uuid);
        if (!file.exists()) return new PlayerData(playerName);

        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        PlayerData data = new PlayerData(yml.getString("name", playerName));

        if (yml.isConfigurationSection("hearts")) {
            for (String group : yml.getConfigurationSection("hearts").getKeys(false)) {
                data.setHearts(group, yml.getInt("hearts." + group));
            }
        }
        if (yml.isConfigurationSection("banned")) {
            for (String group : yml.getConfigurationSection("banned").getKeys(false)) {
                data.setBanned(group, yml.getBoolean("banned." + group));
            }
        }
        return data;
    }

    // ── Save ─────────────────────────────────────────────────────────────────

    public void save(UUID uuid) {
        PlayerData data = cache.get(uuid);
        if (data == null) return;
        File file = fileFor(uuid);
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("name", data.getPlayerName());
        data.getAllHearts().forEach((group, hearts) -> yml.set("hearts." + group, hearts));
        data.getAllBanned().forEach((group, banned) -> yml.set("banned." + group, banned));
        try { yml.save(file); } catch (IOException e) {
            plugin.getLogger().severe("Failed to save data for " + uuid + ": " + e.getMessage());
        }
    }

    public void saveAll() {
        cache.keySet().forEach(this::save);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private File fileFor(UUID uuid) {
        return new File(dataFolder, uuid + ".yml");
    }

    public void invalidate(UUID uuid) {
        save(uuid);
        cache.remove(uuid);
    }
}