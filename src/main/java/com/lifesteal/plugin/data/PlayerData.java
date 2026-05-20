package com.lifesteal.plugin.data;

import java.util.HashMap;
import java.util.Map;

/**
 * Stores a player's lifesteal data across all world groups.
 * Key = group name, value = heart count.
 */
public class PlayerData {

    private final String playerName;
    /** Hearts per world group. */
    private final Map<String, Integer> hearts = new HashMap<>();
    /** Whether the player is eliminated (banned) per world group. */
    private final Map<String, Boolean> banned = new HashMap<>();

    public PlayerData(String playerName) {
        this.playerName = playerName;
    }

    public String getPlayerName() { return playerName; }

    public int getHearts(String group, int defaultHearts) {
        return hearts.getOrDefault(group, defaultHearts);
    }

    public void setHearts(String group, int amount) {
        hearts.put(group, amount);
    }

    public boolean isBanned(String group) {
        return banned.getOrDefault(group, false);
    }

    public void setBanned(String group, boolean value) {
        banned.put(group, value);
    }

    public Map<String, Integer> getAllHearts() { return hearts; }
    public Map<String, Boolean> getAllBanned() { return banned; }
}