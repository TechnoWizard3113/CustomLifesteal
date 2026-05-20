package com.lifesteal.plugin.managers;

import com.lifesteal.plugin.LifestealPlugin;
import com.lifesteal.plugin.data.PlayerData;
import com.lifesteal.plugin.data.WorldGroup;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

/**
 * Core lifesteal logic — heart changes, health sync, elimination.
 */
public class LifestealManager {

    private final LifestealPlugin plugin;

    public LifestealManager(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    // ── Heart operations ──────────────────────────────────────────────────────

    /**
     * Called when killer kills victim in a lifesteal-enabled world.
     * Gives killer +heartsOnKill, takes victim -heartsOnDeath.
     */
    public void handleKill(Player killer, Player victim, WorldGroup group) {
        int heartsOnKill  = plugin.getConfig().getInt("settings.hearts-on-kill", 1);
        int heartsOnDeath = plugin.getConfig().getInt("settings.hearts-on-death", 1);

        addHearts(killer, group, heartsOnKill);
        removeHearts(victim, group, heartsOnDeath);
    }

    public void addHearts(Player player, WorldGroup group, int amount) {
        int max = plugin.getConfig().getInt("settings.max-hearts", 20);
        PlayerData data = getData(player);
        int current = data.getHearts(group.getName(), defaultHearts());
        int newHearts = Math.min(max, current + amount);
        data.setHearts(group.getName(), newHearts);
        syncHealth(player, newHearts);
        save(player);

        player.sendMessage(color("&a+" + amount + " heart(s)! &7You now have &c" + newHearts + " &7hearts in &e" + group.getName() + "&7."));
    }

    public void removeHearts(Player player, WorldGroup group, int amount) {
        PlayerData data = getData(player);
        int current = data.getHearts(group.getName(), defaultHearts());
        int newHearts = Math.max(0, current - amount);
        data.setHearts(group.getName(), newHearts);
        save(player);

        if (newHearts <= 0) {
            eliminate(player, group);
        } else {
            syncHealth(player, newHearts);
            player.sendMessage(color("&c-" + amount + " heart(s)! &7You now have &c" + newHearts + " &7hearts in &e" + group.getName() + "&7."));
        }
    }

    public void setHearts(Player player, WorldGroup group, int amount) {
        int min = plugin.getConfig().getInt("settings.min-hearts", 0);
        int max = plugin.getConfig().getInt("settings.max-hearts", 20);
        int clamped = Math.max(min, Math.min(max, amount));
        PlayerData data = getData(player);
        data.setHearts(group.getName(), clamped);
        syncHealth(player, clamped);
        save(player);
    }

    public void resetHearts(Player player, WorldGroup group) {
        setHearts(player, group, defaultHearts());
        player.sendMessage(color("&aYour hearts in &e" + group.getName() + " &ahave been reset to &c" + defaultHearts() + "&a."));
    }

    public int getHearts(Player player, WorldGroup group) {
        return getData(player).getHearts(group.getName(), defaultHearts());
    }

    // ── Health sync ───────────────────────────────────────────────────────────

    /**
     * Syncs a player's max health attribute to match their current heart count.
     * Minecraft health is in half-hearts, so hearts * 2 = max health.
     */
    public void syncHealth(Player player, int hearts) {
        AttributeInstance attr = player.getAttribute(Attribute.MAX_HEALTH);
        if (attr == null) return;
        double newMax = hearts * 2.0;
        attr.setBaseValue(newMax);
        // Clamp current health to new max
        if (player.getHealth() > newMax) player.setHealth(newMax);
    }

    /**
     * Called when a player joins or changes worlds — reloads their max health
     * for the group that world belongs to.
     */
    public void applyHealthForWorld(Player player, String worldName) {
        WorldGroup group = plugin.getWorldGroupManager().getGroupForWorld(worldName);
        if (group == null) return; // world not in any lifesteal group
        int hearts = getData(player).getHearts(group.getName(), defaultHearts());
        syncHealth(player, hearts);
    }

    // ── Elimination ───────────────────────────────────────────────────────────

    public void eliminate(Player player, WorldGroup group) {
        PlayerData data = getData(player);
        data.setHearts(group.getName(), 0);
        data.setBanned(group.getName(), true);
        save(player);

        // Broadcast
        String msg = plugin.getConfig().getString("settings.elimination-broadcast",
                        "&c&l%player% &r&7has been eliminated from &c%group%&7!")
                .replace("%player%", player.getName())
                .replace("%group%", group.getName());
        Bukkit.broadcast(color(msg));

        // Run elimination command
        String cmd = plugin.getConfig().getString("settings.elimination-command", "mvtp %player% hub")
                .replace("%player%", player.getName());
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    public void unban(Player player, WorldGroup group) {
        PlayerData data = getData(player);
        data.setBanned(group.getName(), false);
        data.setHearts(group.getName(), defaultHearts());
        syncHealth(player, defaultHearts());
        save(player);
    }

    public boolean isBanned(Player player, WorldGroup group) {
        return getData(player).isBanned(group.getName());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private PlayerData getData(Player player) {
        return plugin.getPlayerDataManager().get(player.getUniqueId(), player.getName());
    }

    private void save(Player player) {
        plugin.getPlayerDataManager().save(player.getUniqueId());
    }

    private int defaultHearts() {
        return plugin.getConfig().getInt("settings.default-hearts", 10);
    }

    private Component color(String msg) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(msg);
    }
}