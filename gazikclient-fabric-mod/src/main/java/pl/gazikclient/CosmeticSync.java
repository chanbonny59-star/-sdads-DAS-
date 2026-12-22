package pl.gazikclient;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;

/** Lightweight public profile sync. Rendering is provided by the in-game cosmetic renderer. */
public final class CosmeticSync {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private static final Map<String, JsonObject> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Long> LAST_REQUEST = new ConcurrentHashMap<>();
    private static String apiBase = "http://127.0.0.1:8787";
    private static long lastConfigRead = 0L;

    private static void refreshApiBase() {
        long now = System.currentTimeMillis();
        if (now - lastConfigRead < 10_000) return;
        lastConfigRead = now;
        try {
            Path config = FabricLoader.getInstance().getConfigDir().resolve("gazikclient-api.txt");
            if (Files.exists(config)) {
                String value = Files.readString(config).trim();
                if (value.startsWith("https://") || value.startsWith("http://127.0.0.1") || value.startsWith("http://localhost")) {
                    apiBase = value.replaceAll("/+$", "");
                }
            }
        } catch (Exception ignored) { }
    }
    private CosmeticSync() {}

    public static void setApiBase(String base) {
        if (base != null && base.startsWith("https://")) apiBase = base.replaceAll("/+$", "");
    }
    public static JsonObject get(String minecraftName) {
        if (minecraftName == null) return null;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.player != null
                && client.player.getGameProfile().getName().equalsIgnoreCase(minecraftName)) {
            JsonObject local = getLocalCosmetics();
            if (local != null) return local;
        }
        return CACHE.get(minecraftName.toLowerCase(java.util.Locale.ROOT));
    }

    /**
     * Resolve cosmetics by the rendered entity id first. Display names can differ
     * from the authenticated Minecraft profile name (scoreboard/team formatting,
     * nick plugins, etc.), so the local player's cosmetic must not depend on state.name.
     */
    public static JsonObject get(String minecraftName, int renderedEntityId) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.player != null
                && client.player.getId() == renderedEntityId) {
            JsonObject local = getLocalCosmetics();
            if (local != null) return local;
        }
        return get(minecraftName);
    }

    private static JsonObject getLocalCosmetics() {
        try {
            Path local = FabricLoader.getInstance().getConfigDir().resolve("sakuraclient-cosmetics.json");
            if (!Files.exists(local)) return null;
            JsonObject saved = JsonParser.parseString(Files.readString(local)).getAsJsonObject();
            if (saved.has("hat") && saved.get("hat").isJsonPrimitive()
                    && "hat_santa".equals(saved.get("hat").getAsString())) {
                JsonObject profile = new JsonObject();
                JsonObject equipment = new JsonObject();
                equipment.addProperty("hat", "hat_santa");
                profile.add("equipment", equipment);
                return profile;
            }
        } catch (Exception error) {
            System.err.println("[GazikClient] Nie można odczytać lokalnych kosmetyków: " + error.getMessage());
        }
        return null;
    }

    private static void requestProfile(String name, long now) {
        if (name == null || name.isBlank()) return;
        String key = name.toLowerCase(java.util.Locale.ROOT);
        long last = LAST_REQUEST.getOrDefault(key, 0L);
        if (now - last < 10_000) return;
        LAST_REQUEST.put(key, now);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(apiBase + "/v1/player/" + name))
                .timeout(Duration.ofSeconds(5)).GET().build();
            HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
                if (response.statusCode() == 200) {
                    try {
                        JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
                        JsonObject player = root.getAsJsonObject("player");
                        if (player != null) {
                            JsonObject normalized = player.deepCopy();
                            if (!normalized.has("equipment") || !normalized.get("equipment").isJsonObject()) {
                                JsonObject equipped = normalized.has("equipped") && normalized.get("equipped").isJsonObject()
                                        ? normalized.getAsJsonObject("equipped") : new JsonObject();
                                JsonObject equipment = new JsonObject();
                                if (equipped.has("hat") && "hat_santa".equals(equipped.get("hat").getAsString())) {
                                    equipment.addProperty("hat", "hat_santa");
                                }
                                normalized.add("equipment", equipment);
                            }
                            CACHE.put(key, normalized);
                        }
                    } catch (Exception ignored) { }
                }
            }).exceptionally(error -> {
                LAST_REQUEST.remove(key);
                return null;
            });
        } catch (Exception ignored) {
            LAST_REQUEST.remove(key);
        }
    }

    public static void tick(MinecraftClient client) {
        refreshApiBase();
        if (client == null || client.getNetworkHandler() == null || client.player == null) return;
        long now = System.currentTimeMillis();

        // Always request the local player explicitly, even if a server omits them
        // from the player-list snapshot during the first ticks after joining.
        requestProfile(client.player.getGameProfile().getName(), now);

        for (PlayerListEntry entry : client.getNetworkHandler().getPlayerList()) {
            requestProfile(entry.getProfile().getName(), now);
        }
    }
}
