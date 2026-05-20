package com.lifesteal.plugin.listeners;

import com.lifesteal.plugin.LifestealPlugin;
import com.lifesteal.plugin.data.WorldGroup;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class LifestealListener implements Listener {

    private final LifestealPlugin plugin;

    public LifestealListener(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    // ── Kill handling ─────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        WorldGroup group = groupFor(victim);
        if (group == null) return;

        Player killer = victim.getKiller();

        // Always remove hearts from victim
        // (heart removal + elimination handled inside LifestealManager)
        if (killer != null && !killer.equals(victim)) {
            // PvP kill — killer gains, victim loses
            plugin.getLifestealManager().handleKill(killer, victim, group);
        } else {
            // Environmental death — victim still loses a heart
            plugin.getLifestealManager().removeHearts(victim, group,
                    plugin.getConfig().getInt("settings.hearts-on-death", 1));
        }
    }

    // ── Ban enforcement — block re-entry into banned world ────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        String newWorld = player.getWorld().getName();
        WorldGroup group = groupFor(player);

        if (group == null) {
            // Entered a non-lifesteal world — reset health to 20 (vanilla)
            plugin.getLifestealManager().syncHealth(player, 20);
            return;
        }

        // Check ban
        if (plugin.getLifestealManager().isBanned(player, group)) {
            player.sendMessage(Component.text("You are eliminated from " + group.getName() + " and cannot enter these worlds.")
                    .color(NamedTextColor.RED));
            // Send back to hub
            String cmd = plugin.getConfig().getString("settings.elimination-command", "mvtp %player% hub")
                    .replace("%player%", player.getName());
            org.bukkit.Bukkit.dispatchCommand(org.bukkit.Bukkit.getConsoleSender(), cmd);
            return;
        }

        // Sync health for this group
        plugin.getLifestealManager().applyHealthForWorld(player, newWorld);
    }

    // ── Join — sync health on login ───────────────────────────────────────────

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Delay by 1 tick so world is fully loaded
        org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
            WorldGroup group = groupFor(player);
            if (group == null) return;

            if (plugin.getLifestealManager().isBanned(player, group)) {
                player.sendMessage(Component.text("You are eliminated from " + group.getName() + ". You cannot play here.")
                        .color(NamedTextColor.RED));
                String cmd = plugin.getConfig().getString("settings.elimination-command", "mvtp %player% hub")
                        .replace("%player%", player.getName());
                org.bukkit.Bukkit.dispatchCommand(org.bukkit.Bukkit.getConsoleSender(), cmd);
                return;
            }

            plugin.getLifestealManager().applyHealthForWorld(player, player.getWorld().getName());
        }, 1L);
    }

    // ── Save data on quit ─────────────────────────────────────────────────────

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getPlayerDataManager().invalidate(event.getPlayer().getUniqueId());
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private WorldGroup groupFor(Player player) {
        return plugin.getWorldGroupManager().getGroupForWorld(player.getWorld().getName());
    }
}