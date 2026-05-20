package com.lifesteal.plugin.data;

import java.util.List;

/**
 * Represents a named group of worlds that share the same heart pool per player.
 */
public class WorldGroup {

    private final String name;
    private final List<String> worlds;
    private boolean enabled;

    public WorldGroup(String name, List<String> worlds, boolean enabled) {
        this.name = name;
        this.worlds = worlds;
        this.enabled = enabled;
    }

    public String getName() { return name; }
    public List<String> getWorlds() { return worlds; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean containsWorld(String worldName) {
        return worlds.stream().anyMatch(w -> w.equalsIgnoreCase(worldName));
    }
}