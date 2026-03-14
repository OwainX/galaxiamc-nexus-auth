package com.galaxiamc.nexusauth;

import com.galaxiamc.nexusauth.api.NexusApiClient;
import com.galaxiamc.nexusauth.commands.NexusCommand;
import com.galaxiamc.nexusauth.config.ConfigManager;
import com.galaxiamc.nexusauth.data.LinkCache;
import com.galaxiamc.nexusauth.listeners.PlayerLoginListener;
import org.bukkit.plugin.java.JavaPlugin;

public class NexusAuthPlugin extends JavaPlugin {
    private ConfigManager configManager;
    private LinkCache linkCache;
    private NexusApiClient apiClient;

    @Override
    public void onEnable() {
        configManager = new ConfigManager(this);
        configManager.loadConfig();
        
        linkCache = new LinkCache(this);
        linkCache.load();
        
        apiClient = new NexusApiClient(configManager, linkCache);
        
        getCommand("nexus").setExecutor(new NexusCommand(this, configManager, linkCache, apiClient));
        getServer().getPluginManager().registerEvents(new PlayerLoginListener(configManager, linkCache), this);
        
        getLogger().info("GalaxiaMC Nexus Auth enabled!");
    }

    @Override
    public void onDisable() {
        if (linkCache != null) {
            linkCache.save();
        }
        getLogger().info("GalaxiaMC Nexus Auth disabled!");
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public LinkCache getLinkCache() {
        return linkCache;
    }

    public NexusApiClient getApiClient() {
        return apiClient;
    }
}
