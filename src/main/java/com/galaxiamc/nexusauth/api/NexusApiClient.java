package com.galaxiamc.nexusauth.api;

import com.galaxiamc.nexusauth.config.ConfigManager;
import com.galaxiamc.nexusauth.data.LinkCache;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class NexusApiClient {
    private final ConfigManager config;
    private final LinkCache linkCache;
    private final HttpClient httpClient;
    private final Gson gson;

    public NexusApiClient(ConfigManager config, LinkCache linkCache) {
        this.config = config;
        this.linkCache = linkCache;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.gson = new Gson();
    }

    public CompletableFuture<CodeResponse> requestCode(UUID minecraftUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JsonObject body = new JsonObject();
                body.addProperty("minecraft_uuid", minecraftUuid.toString());
                body.addProperty("server_id", "galaxiamc");

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(config.getApiUrl() + "/api/v1/auth/minecraft/request_code"))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + config.getApiSecret())
                        .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                        .timeout(Duration.ofSeconds(10))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    JsonObject json = gson.fromJson(response.body(), JsonObject.class);
                    String code = json.get("code").getAsString();
                    int expiresIn = json.get("expires_in").getAsInt();
                    return new CodeResponse(true, code, expiresIn, null);
                } else {
                    return new CodeResponse(false, null, 0, "Server returned status: " + response.statusCode());
                }
            } catch (Exception e) {
                return new CodeResponse(false, null, 0, "Error: " + e.getMessage());
            }
        });
    }

    public CompletableFuture<LinkResponse> submitCode(String code, UUID minecraftUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JsonObject body = new JsonObject();
                body.addProperty("code", code);
                body.addProperty("minecraft_uuid", minecraftUuid.toString());

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(config.getApiUrl() + "/api/v1/auth/minecraft/link"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                        .timeout(Duration.ofSeconds(10))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    JsonObject json = gson.fromJson(response.body(), JsonObject.class);
                    boolean success = json.has("success") && json.get("success").getAsBoolean();
                    String username = json.has("nexus_username") ? json.get("nexus_username").getAsString() : null;
                    
                    if (success && username != null) {
                        linkCache.link(minecraftUuid, username);
                        return new LinkResponse(true, username, null);
                    } else {
                        return new LinkResponse(false, null, "Invalid response from server");
                    }
                } else {
                    return new LinkResponse(false, null, "Invalid or expired code");
                }
            } catch (Exception e) {
                return new LinkResponse(false, null, "Error: " + e.getMessage());
            }
        });
    }

    public CompletableFuture<Boolean> unlinkAccount(UUID minecraftUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JsonObject body = new JsonObject();
                body.addProperty("minecraft_uuid", minecraftUuid.toString());

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(config.getApiUrl() + "/api/v1/auth/minecraft/link"))
                        .header("Content-Type", "application/json")
                        .method("DELETE", HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                        .timeout(Duration.ofSeconds(10))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    linkCache.unlink(minecraftUuid);
                    return true;
                }
                return false;
            } catch (Exception e) {
                return false;
            }
        });
    }

    public CompletableFuture<StatusResponse> getStatus(UUID minecraftUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(config.getApiUrl() + "/api/v1/auth/minecraft/status/" + minecraftUuid.toString()))
                        .header("Content-Type", "application/json")
                        .GET()
                        .timeout(Duration.ofSeconds(10))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    JsonObject json = gson.fromJson(response.body(), JsonObject.class);
                    boolean linked = json.has("linked") && json.get("linked").getAsBoolean();
                    String username = json.has("nexus_username") ? json.get("nexus_username").getAsString() : null;
                    
                    if (linked && username != null) {
                        linkCache.link(minecraftUuid, username);
                    }
                    return new StatusResponse(linked, username);
                } else {
                    return new StatusResponse(false, null);
                }
            } catch (Exception e) {
                return new StatusResponse(false, null);
            }
        });
    }

    public static class CodeResponse {
        public final boolean success;
        public final String code;
        public final int expiresIn;
        public final String error;

        public CodeResponse(boolean success, String code, int expiresIn, String error) {
            this.success = success;
            this.code = code;
            this.expiresIn = expiresIn;
            this.error = error;
        }
    }

    public static class LinkResponse {
        public final boolean success;
        public final String username;
        public final String error;

        public LinkResponse(boolean success, String username, String error) {
            this.success = success;
            this.username = username;
            this.error = error;
        }
    }

    public static class StatusResponse {
        public final boolean linked;
        public final String username;

        public StatusResponse(boolean linked, String username) {
            this.linked = linked;
            this.username = username;
        }
    }
}
