package com.galaxiamc.nexusauth.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LinkCache {
    private final JavaPlugin plugin;
    private final File dataFile;
    private final Map<UUID, String> linkedAccounts;
    private final Gson gson;

    public LinkCache(JavaPlugin plugin) {
        this.plugin = plugin;
        this.linkedAccounts = new ConcurrentHashMap<>();
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        
        File dataFolder = new File(plugin.getDataFolder(), "data");
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        this.dataFile = new File(dataFolder, "linked-accounts.json");
    }

    public void load() {
        if (!dataFile.exists()) {
            return;
        }

        try (FileReader reader = new FileReader(dataFile)) {
            Type type = new TypeToken<Map<String, String>>(){}.getType();
            Map<String, String> data = gson.fromJson(reader, type);
            
            if (data != null) {
                linkedAccounts.clear();
                data.forEach((uuidStr, username) -> {
                    try {
                        linkedAccounts.put(UUID.fromString(uuidStr), username);
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("Invalid UUID in cache: " + uuidStr);
                    }
                });
                plugin.getLogger().info("Loaded " + linkedAccounts.size() + " linked accounts");
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to load linked accounts: " + e.getMessage());
        }
    }

    public void save() {
        try {
            if (!dataFile.getParentFile().exists()) {
                dataFile.getParentFile().mkdirs();
            }

            Map<String, String> data = new HashMap<>();
            linkedAccounts.forEach((uuid, username) -> data.put(uuid.toString(), username));

            try (FileWriter writer = new FileWriter(dataFile)) {
                gson.toJson(data, writer);
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save linked accounts: " + e.getMessage());
        }
    }

    public String getLinkedUsername(UUID uuid) {
        return linkedAccounts.get(uuid);
    }

    public boolean isLinked(UUID uuid) {
        return linkedAccounts.containsKey(uuid);
    }

    public void link(UUID uuid, String username) {
        linkedAccounts.put(uuid, username);
        save();
    }

    public void unlink(UUID uuid) {
        linkedAccounts.remove(uuid);
        save();
    }

    public Map<UUID, String> getAllLinked() {
        return new HashMap<>(linkedAccounts);
    }
}
