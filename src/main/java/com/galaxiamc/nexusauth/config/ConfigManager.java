package com.galaxiamc.nexusauth.config;

import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

public class ConfigManager {
    private final JavaPlugin plugin;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
    }

    public void reloadConfig() {
        plugin.reloadConfig();
    }

    public String getApiUrl() {
        return plugin.getConfig().getString("nexus.api-url", "http://192.168.0.3:4000");
    }

    public String getApiSecret() {
        return plugin.getConfig().getString("nexus.api-secret", "server-secret-changeme");
    }

    public String getMessage(String key) {
        String message = plugin.getConfig().getString("nexus.messages." + key, "");
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public String formatMessage(String key, String... replacements) {
        String message = getMessage(key);
        for (int i = 0; i < replacements.length; i += 2) {
            if (i + 1 < replacements.length) {
                message = message.replace("{" + replacements[i] + "}", replacements[i + 1]);
            }
        }
        return message;
    }
}
