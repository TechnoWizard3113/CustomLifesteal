package com.lifesteal.plugin.commands;

import com.lifesteal.plugin.LifestealPlugin;
import com.lifesteal.plugin.data.WorldGroup;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * /lifesteal <subcommand> [args]
 *
 *   hearts [player] [group]         — show hearts (defaults to self + current world group)
 *   set <player> <group> <amount>   — set hearts (admin)
 *   add <player> <group> <amount>   — add hearts (admin)
 *   remove <player> <group> <amount>— remove hearts (admin)
 *   reset <player> [group]          — reset to default (admin)
 *   ban <player> <group>            — eliminate a player (admin)
 *   unban <player> <group>          — unban a player (admin)
 *   reload                          — reload config (admin)
 */
public class LifestealCommand implements CommandExecutor, TabCompleter {

    private final LifestealPlugin plugin;
    private static final List<String> PLAYER_SUBS = List.of("hearts");
    private static final List<String> ADMIN_SUBS  = List.of("hearts", "set", "add", "remove", "reset", "ban", "unban", "reload");

    public LifestealCommand(LifestealPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {

            // ── hearts [player] [group] ──────────────────────────────────────
            case "hearts" -> {
                Player target = resolvePlayer(sender, args, 1);
                if (target == null) return true;
                WorldGroup group = resolveGroup(sender, target, args, 2);
                if (group == null) return true;

                int hearts = plugin.getLifestealManager().getHearts(target, group);
                boolean banned = plugin.getLifestealManager().isBanned(target, group);
                String status = banned ? " &c(ELIMINATED)" : "";
                sender.sendMessage(color("&e" + target.getName() + " &7has &c" + hearts
                        + " &7hearts in &e" + group.getName() + "&7." + status));
            }

            // ── set <player> <group> <amount> ────────────────────────────────
            case "set" -> {
                if (!assertAdmin(sender)) return true;
                if (args.length < 4) { sender.sendMessage(color("&cUsage: /lifesteal set <player> <group> <amount>")); return true; }
                Player target = requireOnlinePlayer(sender, args[1]);
                if (target == null) return true;
                WorldGroup group = requireGroup(sender, args[2]);
                if (group == null) return true;
                int amount = parseInt(sender, args[3]);
                if (amount < 0) return true;
                plugin.getLifestealManager().setHearts(target, group, amount);
                sender.sendMessage(color("&aSet &e" + target.getName() + "&a's hearts in &e" + group.getName() + " &ato &c" + amount + "&a."));
            }

            // ── add <player> <group> <amount> ────────────────────────────────
            case "add" -> {
                if (!assertAdmin(sender)) return true;
                if (args.length < 4) { sender.sendMessage(color("&cUsage: /lifesteal add <player> <group> <amount>")); return true; }
                Player target = requireOnlinePlayer(sender, args[1]);
                if (target == null) return true;
                WorldGroup group = requireGroup(sender, args[2]);
                if (group == null) return true;
                int amount = parseInt(sender, args[3]);
                if (amount < 0) return true;
                plugin.getLifestealManager().addHearts(target, group, amount);
                sender.sendMessage(color("&aAdded &c" + amount + " &ahearts to &e" + target.getName() + " &ain &e" + group.getName() + "&a."));
            }

            // ── remove <player> <group> <amount> ─────────────────────────────
            case "remove" -> {
                if (!assertAdmin(sender)) return true;
                if (args.length < 4) { sender.sendMessage(color("&cUsage: /lifesteal remove <player> <group> <amount>")); return true; }
                Player target = requireOnlinePlayer(sender, args[1]);
                if (target == null) return true;
                WorldGroup group = requireGroup(sender, args[2]);
                if (group == null) return true;
                int amount = parseInt(sender, args[3]);
                if (amount < 0) return true;
                plugin.getLifestealManager().removeHearts(target, group, amount);
                sender.sendMessage(color("&aRemoved &c" + amount + " &ahearts from &e" + target.getName() + " &ain &e" + group.getName() + "&a."));
            }

            // ── reset <player> [group] ────────────────────────────────────────
            case "reset" -> {
                if (!assertAdmin(sender)) return true;
                if (args.length < 2) { sender.sendMessage(color("&cUsage: /lifesteal reset <player> [group]")); return true; }
                Player target = requireOnlinePlayer(sender, args[1]);
                if (target == null) return true;
                if (args.length >= 3) {
                    WorldGroup group = requireGroup(sender, args[2]);
                    if (group == null) return true;
                    plugin.getLifestealManager().resetHearts(target, group);
                    sender.sendMessage(color("&aReset &e" + target.getName() + "&a's hearts in &e" + group.getName() + "&a."));
                } else {
                    // Reset all groups
                    for (WorldGroup group : plugin.getWorldGroupManager().getAllGroups()) {
                        plugin.getLifestealManager().resetHearts(target, group);
                    }
                    sender.sendMessage(color("&aReset &e" + target.getName() + "&a's hearts in all groups."));
                }
            }

            // ── ban <player> <group> ──────────────────────────────────────────
            case "ban" -> {
                if (!assertAdmin(sender)) return true;
                if (args.length < 3) { sender.sendMessage(color("&cUsage: /lifesteal ban <player> <group>")); return true; }
                Player target = requireOnlinePlayer(sender, args[1]);
                if (target == null) return true;
                WorldGroup group = requireGroup(sender, args[2]);
                if (group == null) return true;
                plugin.getLifestealManager().eliminate(target, group);
                sender.sendMessage(color("&aEliminated &e" + target.getName() + " &afrom &e" + group.getName() + "&a."));
            }

            // ── unban <player> <group> ────────────────────────────────────────
            case "unban" -> {
                if (!assertAdmin(sender)) return true;
                if (args.length < 3) { sender.sendMessage(color("&cUsage: /lifesteal unban <player> <group>")); return true; }
                Player target = requireOnlinePlayer(sender, args[1]);
                if (target == null) return true;
                WorldGroup group = requireGroup(sender, args[2]);
                if (group == null) return true;
                plugin.getLifestealManager().unban(target, group);
                sender.sendMessage(color("&aUnbanned &e" + target.getName() + " &afrom &e" + group.getName() + "&a. Hearts reset to default."));
            }

            // ── reload ────────────────────────────────────────────────────────
            case "reload" -> {
                if (!assertAdmin(sender)) return true;
                plugin.reloadConfig();
                plugin.getWorldGroupManager().reload();
                sender.sendMessage(color("&aLifesteal config reloaded. &e"
                        + plugin.getWorldGroupManager().getGroupCount() + " &agroup(s) loaded."));
            }

            default -> sendHelp(sender);
        }
        return true;
    }

    // ── Tab completion ────────────────────────────────────────────────────────

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> subs = sender.hasPermission("lifesteal.admin") ? ADMIN_SUBS : PLAYER_SUBS;

        if (args.length == 1) {
            return subs.stream().filter(s -> s.startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        if (args.length == 2 && !args[0].equalsIgnoreCase("reload")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 3) {
            String sub = args[0].toLowerCase();
            if (List.of("set","add","remove","reset","ban","unban","hearts").contains(sub)) {
                return plugin.getWorldGroupManager().getAllGroups().stream()
                        .map(g -> g.getName())
                        .filter(n -> n.toLowerCase().startsWith(args[2].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }
        return List.of();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(color("&e&lLifesteal Commands:"));
        sender.sendMessage(color("&f/lifesteal hearts &7[player] [group] &8— check hearts"));
        if (sender.hasPermission("lifesteal.admin")) {
            sender.sendMessage(color("&f/lifesteal set &7<player> <group> <amount>"));
            sender.sendMessage(color("&f/lifesteal add &7<player> <group> <amount>"));
            sender.sendMessage(color("&f/lifesteal remove &7<player> <group> <amount>"));
            sender.sendMessage(color("&f/lifesteal reset &7<player> [group]"));
            sender.sendMessage(color("&f/lifesteal ban &7<player> <group>"));
            sender.sendMessage(color("&f/lifesteal unban &7<player> <group>"));
            sender.sendMessage(color("&f/lifesteal reload"));
        }
    }

    private boolean assertAdmin(CommandSender sender) {
        if (!sender.hasPermission("lifesteal.admin")) {
            sender.sendMessage(Component.text("No permission.").color(NamedTextColor.RED));
            return false;
        }
        return true;
    }

    private Player resolvePlayer(CommandSender sender, String[] args, int index) {
        if (args.length > index) return requireOnlinePlayer(sender, args[index]);
        if (sender instanceof Player p) return p;
        sender.sendMessage(color("&cSpecify a player when using from console."));
        return null;
    }

    private WorldGroup resolveGroup(CommandSender sender, Player target, String[] args, int index) {
        if (args.length > index) return requireGroup(sender, args[index]);
        // Default to the group the target is currently in
        WorldGroup group = plugin.getWorldGroupManager().getGroupForWorld(target.getWorld().getName());
        if (group == null) {
            sender.sendMessage(color("&c" + target.getName() + " is not in a lifesteal world. Specify a group name."));
        }
        return group;
    }

    private Player requireOnlinePlayer(CommandSender sender, String name) {
        Player p = Bukkit.getPlayerExact(name);
        if (p == null) sender.sendMessage(color("&cPlayer not found or offline: " + name));
        return p;
    }

    private WorldGroup requireGroup(CommandSender sender, String name) {
        WorldGroup group = plugin.getWorldGroupManager().getGroup(name);
        if (group == null) sender.sendMessage(color("&cUnknown world group: " + name
                + ". Check your config.yml world-groups."));
        return group;
    }

    private int parseInt(CommandSender sender, String s) {
        try { return Integer.parseInt(s); }
        catch (NumberFormatException e) {
            sender.sendMessage(color("&cInvalid number: " + s));
            return -1;
        }
    }

    private Component color(String msg) {
        return net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
                .legacyAmpersand().deserialize(msg);
    }
}