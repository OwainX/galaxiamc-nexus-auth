package com.galaxiamc.nexusauth.listeners;

import com.galaxiamc.nexusauth.config.ConfigManager;
import com.galaxiamc.nexusauth.data.LinkCache;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

public class PlayerLoginListener implements Listener {
    private final ConfigManager config;
    private final LinkCache linkCache;

    public PlayerLoginListener(ConfigManager config, LinkCache linkCache) {
        this.config = config;
        this.linkCache = linkCache;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        String username = linkCache.getLinkedUsername(uuid);

        if (username != null) {
            player.sendMessage("§a✅ Welcome back! You're linked to Nexus as §b" + username);
            player.sendMessage("§7Profile: §bnexus.local:4002/u/" + username);
        } else {
            player.sendMessage("§7You're not linked to Nexus. Use §e/nexus link §7to get started!");
        }
    }
}
