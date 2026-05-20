package com.lifesteal.plugin.managers;

import com.lifesteal.plugin.LifestealPlugin;
import com.lifesteal.plugin.data.WorldGroup;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * Loads and provides access to world groups defined in config.yml.
 */
public class WorldGroupManager {

    private final LifestealPlugin plugin;
    private final Map<String, WorldGroup> groups = new LinkedHashMap<>();

    public WorldGroupManager(LifestealPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        groups.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("world-groups");
        if (section == null) {
            plugin.getLogger().warning("No world-groups found in config.yml!");
            return;
        }
        for (String groupName : section.getKeys(false)) {
            ConfigurationSection grp = section.getConfigurationSection(groupName);
            if (grp == null) continue;
            boolean enabled = grp.getBoolean("enabled", true);
            List<String> worlds = grp.getStringList("worlds");
            groups.put(groupName, new WorldGroup(groupName, worlds, enabled));
        }
    }

    /**
     * Returns the WorldGroup that contains the given world name, or null if none.
     */
    public WorldGroup getGroupForWorld(String worldName) {
        for (WorldGroup group : groups.values()) {
            if (group.isEnabled() && group.containsWorld(worldName)) return group;
        }
        return null;
    }

    public WorldGroup getGroup(String name) {
        return groups.get(name);
    }

    public Collection<WorldGroup> getAllGroups() {
        return groups.values();
    }

    public int getGroupCount() {
        return groups.size();
    }
}