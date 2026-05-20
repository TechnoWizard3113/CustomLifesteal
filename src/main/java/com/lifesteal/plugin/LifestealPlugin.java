package com.lifesteal.plugin;

import com.lifesteal.plugin.commands.LifestealCommand;
import com.lifesteal.plugin.managers.PlayerDataManager;
import com.lifesteal.plugin.listeners.LifestealListener;
import com.lifesteal.plugin.managers.LifestealManager;
import com.lifesteal.plugin.managers.WorldGroupManager;
import org.bukkit.plugin.java.JavaPlugin;

public class LifestealPlugin extends JavaPlugin {

    private static LifestealPlugin instance;
    private WorldGroupManager worldGroupManager;
    private PlayerDataManager playerDataManager;
    private LifestealManager lifestealManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        worldGroupManager  = new WorldGroupManager(this);
        playerDataManager  = new PlayerDataManager(this);
        lifestealManager   = new LifestealManager(this);

        LifestealCommand cmd = new LifestealCommand(this);
        getCommand("lifesteal").setExecutor(cmd);
        getCommand("lifesteal").setTabCompleter(cmd);

        getServer().getPluginManager().registerEvents(new LifestealListener(this), this);

        getLogger().info("Lifesteal enabled. " + worldGroupManager.getGroupCount() + " world group(s) loaded.");
    }

    @Override
    public void onDisable() {
        if (playerDataManager != null) playerDataManager.saveAll();
        getLogger().info("Lifesteal disabled. All player data saved.");
    }

    public static LifestealPlugin getInstance() { return instance; }
    public WorldGroupManager getWorldGroupManager() { return worldGroupManager; }
    public PlayerDataManager getPlayerDataManager() { return playerDataManager; }
    public LifestealManager getLifestealManager()   { return lifestealManager; }
}