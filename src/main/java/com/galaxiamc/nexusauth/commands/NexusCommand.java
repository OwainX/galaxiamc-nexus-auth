package com.galaxiamc.nexusauth.commands;

import com.galaxiamc.nexusauth.NexusAuthPlugin;
import com.galaxiamc.nexusauth.api.NexusApiClient;
import com.galaxiamc.nexusauth.config.ConfigManager;
import com.galaxiamc.nexusauth.data.LinkCache;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class NexusCommand implements CommandExecutor {
    private final NexusAuthPlugin plugin;
    private final ConfigManager config;
    private final LinkCache linkCache;
    private final NexusApiClient apiClient;

    public NexusCommand(NexusAuthPlugin plugin, ConfigManager config, LinkCache linkCache, NexusApiClient apiClient) {
        this.plugin = plugin;
        this.config = config;
        this.linkCache = linkCache;
        this.apiClient = apiClient;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cThis command can only be used by players.");
                return true;
            }
            Player player = (Player) sender;
            showStatus(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "link":
                if (!(sender instanceof Player)) {
                    sender.sendMessage("§cThis command can only be used by players.");
                    return true;
                }
                if (!sender.hasPermission("nexus.link")) {
                    sender.sendMessage("§cYou don't have permission to use this command.");
                    return true;
                }
                Player player = (Player) sender;
                if (args.length == 1) {
                    requestLinkCode(player);
                } else {
                    submitLinkCode(player, args[1]);
                }
                return true;

            case "unlink":
                if (!(sender instanceof Player)) {
                    sender.sendMessage("§cThis command can only be used by players.");
                    return true;
                }
                if (!sender.hasPermission("nexus.unlink")) {
                    sender.sendMessage("§cYou don't have permission to use this command.");
                    return true;
                }
                unlinkAccount((Player) sender);
                return true;

            case "profile":
                if (!sender.hasPermission("nexus.profile")) {
                    sender.sendMessage("§cYou don't have permission to use this command.");
                    return true;
                }
                if (args.length == 1) {
                    if (!(sender instanceof Player)) {
                        sender.sendMessage("§cPlease specify a player name.");
                        return true;
                    }
                    showProfile(sender, ((Player) sender).getName());
                } else {
                    showProfile(sender, args[1]);
                }
                return true;

            case "reload":
                if (!sender.hasPermission("nexus.admin")) {
                    sender.sendMessage("§cYou don't have permission to use this command.");
                    return true;
                }
                config.reloadConfig();
                sender.sendMessage("§aConfiguration reloaded!");
                return true;

            default:
                sender.sendMessage("§cUsage: /nexus [link|unlink|profile|reload]");
                return true;
        }
    }

    private void showStatus(Player player) {
        UUID uuid = player.getUniqueId();
        String username = linkCache.getLinkedUsername(uuid);

        if (username != null) {
            player.sendMessage("§7Link status: §a✓ Linked");
            player.sendMessage("§7Nexus username: §b" + username);
            player.sendMessage("§7Profile: §bnexus.local:4002/u/" + username);
        } else {
            player.sendMessage(config.getMessage("not-linked"));
        }
    }

    private void requestLinkCode(Player player) {
        UUID uuid = player.getUniqueId();

        if (linkCache.isLinked(uuid)) {
            player.sendMessage(config.getMessage("already-linked"));
            return;
        }

        player.sendMessage("§7Requesting link code...");

        apiClient.requestCode(uuid).thenAccept(response -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (response.success) {
                    String message = config.formatMessage("code-generated", 
                            "code", response.code,
                            "ttl", String.valueOf(response.expiresIn));
                    player.sendMessage(message);
                } else {
                    player.sendMessage("§cFailed to generate code: " + response.error);
                }
            });
        });
    }

    private void submitLinkCode(Player player, String code) {
        UUID uuid = player.getUniqueId();

        if (linkCache.isLinked(uuid)) {
            player.sendMessage(config.getMessage("already-linked"));
            return;
        }

        player.sendMessage("§7Submitting code...");

        apiClient.submitCode(code, uuid).thenAccept(response -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (response.success) {
                    String message = config.formatMessage("linked", "username", response.username);
                    player.sendMessage(message);
                } else {
                    player.sendMessage(config.getMessage("code-invalid"));
                }
            });
        });
    }

    private void unlinkAccount(Player player) {
        UUID uuid = player.getUniqueId();

        if (!linkCache.isLinked(uuid)) {
            player.sendMessage(config.getMessage("not-linked"));
            return;
        }

        player.sendMessage("§7Unlinking account...");

        apiClient.unlinkAccount(uuid).thenAccept(success -> {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (success) {
                    player.sendMessage(config.getMessage("unlinked"));
                } else {
                    player.sendMessage("§cFailed to unlink account.");
                }
            });
        });
    }

    private void showProfile(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        UUID uuid = null;

        if (target != null) {
            uuid = target.getUniqueId();
        } else {
            Player offlineSearch = Bukkit.getPlayerExact(playerName);
            if (offlineSearch != null) {
                uuid = offlineSearch.getUniqueId();
            }
        }

        if (uuid == null) {
            sender.sendMessage("§cPlayer not found.");
            return;
        }

        String username = linkCache.getLinkedUsername(uuid);

        if (username != null) {
            String message = config.formatMessage("profile", 
                    "player", playerName,
                    "username", username);
            sender.sendMessage(message);
        } else {
            sender.sendMessage("§7" + playerName + " is not linked to Nexus.");
        }
    }
}
