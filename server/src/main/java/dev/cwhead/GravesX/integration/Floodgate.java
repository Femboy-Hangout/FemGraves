package dev.cwhead.GravesX.integration;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ranull.graves.Graves;
import com.ranull.graves.type.Grave;
import org.bukkit.entity.Player;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Integration class for the Floodgate API.
 * <p>
 * Handles detection and interaction with Bedrock players
 * connecting via Geyser and Floodgate on Java servers.
 */
public class Floodgate {

    private final Graves plugin;

    /** Reference to the Floodgate API. */
    private final FloodgateApi floodgateApi = FloodgateApi.getInstance();

    /** Config key for the Bedrock skin lookup URL. */
    private static final String SKIN_API_URL_PATH = "settings.integration.floodgate.skin-api-url";

    /** Default: the GeyserMC Global API, which serves the Java skin Floodgate uploaded for a Bedrock player. */
    private static final String DEFAULT_SKIN_API_URL = "https://api.geysermc.org/v2/skin/{xuid}";

    /** Config key for the gamertag to XUID lookup URL. */
    private static final String XUID_API_URL_PATH = "settings.integration.floodgate.xuid-api-url";

    /** Default: the GeyserMC Global API gamertag lookup (knows players who have joined a Geyser server). */
    private static final String DEFAULT_XUID_API_URL = "https://api.geysermc.org/v2/xbox/xuid/{gamertag}";

    /** Skins already fetched, by XUID. Only successful lookups are cached. */
    private final Map<Long, BedrockSkin> skinCache = new ConcurrentHashMap<>();

    /** Lookups in progress, by XUID, so concurrent requests for the same player share one HTTP call. */
    private final Map<Long, CompletableFuture<BedrockSkin>> pendingSkins = new ConcurrentHashMap<>();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /**
     * A Bedrock player's skin as Java "textures" property data.
     *
     * @param value     Base64 textures value
     * @param signature Mojang signature for the value, or null if none
     */
    public record BedrockSkin(String value, String signature) {}
    public Floodgate(Graves plugin) {
        this.plugin = plugin;
    }

    private FloodgateApi api() {
        try {
            return FloodgateApi.getInstance();
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Checks if the given player is a Bedrock (Floodgate) player.
     *
     * @param player the player to check
     * @return true if the player is a Bedrock client, false otherwise
     */
    public boolean isBedrockPlayer(Player player) {
        if (player == null) return false;
        FloodgateApi floodgateApi = api();
        return floodgateApi != null && floodgateApi.isFloodgatePlayer(player.getUniqueId());
    }

    /**
     * Checks if the given player is identified by a Floodgate-specific UUID.
     *
     * @param player the player to check
     * @return true if the player's UUID is a Floodgate ID, false otherwise
     */
    public boolean isFloodgateId(Player player) {
        return player != null && isFloodgateId(player.getUniqueId());
    }

    /**
     * Checks if the given UUID is a Floodgate-specific ID.
     *
     * @param uuid the UUID to check
     * @return true if the UUID belongs to a Bedrock player, false otherwise
     */
    public boolean isFloodgateId(UUID uuid) {
        if (uuid == null) return false;
        FloodgateApi floodgateApi = api();
        return floodgateApi != null && floodgateApi.isFloodgateId(uuid);
    }

    /**
     * Retrieves the Floodgate player instance for the given player.
     *
     * @param player the Bukkit player
     * @return the Floodgate player instance, or null if not a Bedrock player
     */
    public FloodgatePlayer getPlayer(Player player) {
        return player == null ? null : getPlayer(player.getUniqueId());
    }

    /**
     * Retrieves the Floodgate player instance for the given UUID.
     *
     * @param uuid the UUID of the player
     * @return the Floodgate player instance, or null if not found
     */
    public FloodgatePlayer getPlayer(UUID uuid) {
        if (uuid == null) return null;
        FloodgateApi floodgateApi = api();
        return floodgateApi != null ? floodgateApi.getPlayer(uuid) : null;
    }

    /**
     * Gets a normalized UUID for comparison across Java and Bedrock players.
     * <p>
     * If the player is a Bedrock client, this returns the Java-style UUID
     * Floodgate maps them to. Otherwise, returns their Bukkit UUID.
     *
     * @param player the player
     * @return a UUID that can be used for consistent ownership checks
     */
    public UUID getNormalizedUUID(Player player) {
        if (isBedrockPlayer(player)) {
            plugin.debugMessage(player + " detected as bedrock player", 3);
            return Optional.ofNullable(getPlayer(player.getUniqueId()))
                    .map(FloodgatePlayer::getCorrectUniqueId)
                    .orElse(player.getUniqueId());
        }
        plugin.debugMessage(player + " detected as java player", 3);
        return player.getUniqueId();
    }

    /**
     * Gets the Java-style username for a player.
     * <p>
     * For Bedrock players, this will return the username Floodgate assigns for use in Java context.
     * For Java players, this returns the actual Bukkit name.
     *
     * <strong>⚠️ DEPRECATED: Do not use usernames for identity comparisons.</strong><br>
     * Usernames are not unique or stable across both Java and Bedrock. Use {@link #getNormalizedUUID(Player)} instead.
     *
     * @param player the player
     * @return the correct Java-style username for display purposes only
     * @deprecated Use UUIDs for any identity-related logic. This method should only be used for display/UI.
     */
    @Deprecated
    public String getCorrectUsername(Player player) {
        if (isBedrockPlayer(player)) {
            return Optional.ofNullable(getPlayer(player.getUniqueId()))
                    .map(FloodgatePlayer::getJavaUsername)
                    .orElse(player.getName());
        }
        return player.getName();
    }

    /**
     * Retrieves the normalized (Java-style) UUID for a given player.
     * <p>
     * If the player is a Bedrock client connecting through Floodgate,
     * this returns the UUID that Floodgate maps to for consistent identity tracking.
     * Otherwise, returns the player's original Bukkit UUID.
     *
     * @param player the player to normalize
     * @return the correct UUID representing the player in Java context
     */
    public UUID getCorrectUniqueId(Player player) {
        return getCorrectUniqueId(player.getUniqueId());
    }

    /**
     * Gets the Java-corrected unique UUID for the given UUID.
     * <p>
     * If the UUID belongs to a Floodgate (Bedrock) player, this will return the mapped Java UUID.
     * If not, the original UUID is returned.
     *
     * @param uuid the UUID to normalize
     * @return the Java UUID if Bedrock, or the original UUID
     */
    public UUID getCorrectUniqueId(UUID uuid) {
        if (isFloodgateId(uuid)) {
            FloodgatePlayer fgPlayer = getPlayer(uuid);
            if (fgPlayer != null) {
                return fgPlayer.getCorrectUniqueId();
            }
        }
        return uuid;
    }

    /**
     * Returns the XUID of a Bedrock player. Uses the online Floodgate player when there is one; otherwise
     * reads it from the Floodgate UUID, whose low 64 bits are the XUID. Linked players have a Java UUID
     * and no XUID here: their skin resolves through Mojang like any Java player.
     *
     * @param uuid the player's UUID (nullable)
     * @return the XUID, or empty if this is not a Bedrock UUID
     */
    public OptionalLong getXuid(UUID uuid) {
        if (uuid == null) return OptionalLong.empty();

        FloodgatePlayer player = getPlayer(uuid);
        if (player != null && player.getXuid() != null) {
            try {
                return OptionalLong.of(Long.parseLong(player.getXuid()));
            } catch (NumberFormatException ignored) {
            }
        }

        return isFloodgateId(uuid) ? OptionalLong.of(uuid.getLeastSignificantBits()) : OptionalLong.empty();
    }

    /**
     * Checks whether a UUID belongs to an unlinked Bedrock player, whose skin cannot be resolved through Mojang.
     *
     * @param uuid the UUID (nullable)
     * @return true if the skin must be resolved the Bedrock way
     */
    public boolean isBedrockSkinOwner(UUID uuid) {
        return getXuid(uuid).isPresent();
    }

    /**
     * Fetches a Bedrock player's skin from {@code settings.integration.floodgate.skin-api-url} (by default the
     * GeyserMC Global API, the same source Floodgate uses). Runs off the main thread; results are cached.
     * Completes with null if the player is not a Bedrock player, has no skin uploaded yet, lookups are
     * disabled, or the request fails.
     *
     * @param uuid the player's UUID
     * @return a future with the skin, or null
     */
    public CompletableFuture<BedrockSkin> fetchSkin(UUID uuid) {
        OptionalLong xuid = getXuid(uuid);
        return xuid.isPresent() ? fetchSkinByXuid(xuid.getAsLong()) : CompletableFuture.completedFuture(null);
    }

    /**
     * Fetches a Bedrock player's skin by XUID. See {@link #fetchSkin(UUID)}.
     *
     * @param id the XUID
     * @return a future with the skin, or null
     */
    public CompletableFuture<BedrockSkin> fetchSkinByXuid(long id) {
        BedrockSkin cached = skinCache.get(id);
        if (cached != null) return CompletableFuture.completedFuture(cached);

        URI uri = buildUri(SKIN_API_URL_PATH, DEFAULT_SKIN_API_URL, "{xuid}", Long.toString(id));
        if (uri == null) return CompletableFuture.completedFuture(null);

        CompletableFuture<BedrockSkin> future = pendingSkins.computeIfAbsent(id, key -> {
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/json")
                    .header("User-Agent", "GravesX")
                    .GET()
                    .build();

            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(response -> {
                        BedrockSkin skin = response.statusCode() == 200 ? parseSkin(response.body()) : null;
                        if (skin != null) skinCache.put(key, skin);
                        else plugin.debugMessage("[Floodgate] No Bedrock skin for XUID " + key
                                + " (HTTP " + response.statusCode() + ")", 2);
                        return skin;
                    })
                    .exceptionally(throwable -> {
                        plugin.debugMessage("[Floodgate] Bedrock skin lookup failed for XUID " + key + ": " + throwable, 1);
                        return null;
                    });
        });
        // Attached outside computeIfAbsent: a future that is already done runs this immediately.
        future.whenComplete((skin, throwable) -> pendingSkins.remove(id, future));
        return future;
    }

    /**
     * Checks whether a name belongs to a Bedrock player: an online Floodgate player by that name, or a name
     * starting with Floodgate's username prefix (e.g. {@code .Steve}).
     *
     * @param name the name (nullable)
     * @return true if the name is a Bedrock name
     */
    public boolean isBedrockName(String name) {
        if (name == null || name.isEmpty()) return false;

        if (findOnlineBedrockPlayer(name) != null) return true;

        String prefix = getUsernamePrefix();
        return !prefix.isEmpty() && name.startsWith(prefix) && name.length() > prefix.length();
    }

    /**
     * Fetches a Bedrock player's skin by name. Uses the online player's XUID when they are online; otherwise
     * strips Floodgate's prefix and looks the gamertag up through {@code settings.integration.floodgate.xuid-api-url}.
     * Floodgate turns gamertag spaces into underscores, so a name with underscores is also tried with spaces.
     *
     * @param name the Bedrock name, e.g. {@code .Some_Player}
     * @return a future with the skin, or null if it cannot be resolved
     */
    public CompletableFuture<BedrockSkin> fetchSkinByName(String name) {
        if (!isBedrockName(name)) return CompletableFuture.completedFuture(null);

        FloodgatePlayer online = findOnlineBedrockPlayer(name);
        if (online != null) {
            try {
                return fetchSkinByXuid(Long.parseLong(online.getXuid()));
            } catch (NumberFormatException ignored) {
                // fall through to the gamertag lookup
            }
        }

        String prefix = getUsernamePrefix();
        String gamertag = !prefix.isEmpty() && name.startsWith(prefix) ? name.substring(prefix.length()) : name;

        CompletableFuture<OptionalLong> xuid = lookupXuid(gamertag);
        if (gamertag.contains("_")) {
            String spaced = gamertag.replace('_', ' ');
            xuid = xuid.thenCompose(found -> found.isPresent() ? CompletableFuture.completedFuture(found) : lookupXuid(spaced));
        }
        return xuid.thenCompose(found -> found.isPresent()
                ? fetchSkinByXuid(found.getAsLong())
                : CompletableFuture.completedFuture(null));
    }

    /**
     * Stores a fetched skin on the grave and saves it to the database, so it is not fetched again.
     *
     * @param grave the grave
     * @param skin  the skin (ignored if null)
     */
    public void storeSkin(Grave grave, BedrockSkin skin) {
        if (grave == null || skin == null) return;

        grave.setOwnerTexture(skin.value());
        grave.setOwnerTextureSignature(skin.signature());
        plugin.getDataManager().updateGrave(grave, "owner_texture", skin.value());
        plugin.getDataManager().updateGrave(grave, "owner_texture_signature", skin.signature());
    }

    /**
     * Finds an online, unlinked Bedrock player by Java username using Floodgate's own player list
     *
     * @param name the Java username, e.g. {@code .Steve}
     * @return the Floodgate player, or null
     */
    private FloodgatePlayer findOnlineBedrockPlayer(String name) {
        try {
            for (FloodgatePlayer player : floodgateApi.getPlayers()) {
                if (!player.isLinked() && name.equalsIgnoreCase(player.getJavaUsername())) return player;
            }
        } catch (RuntimeException | LinkageError ignored) {
        }
        return null;
    }

    private String getUsernamePrefix() {
        try {
            String prefix = floodgateApi.getPlayerPrefix();
            return prefix != null ? prefix : "";
        } catch (RuntimeException | LinkageError ignored) {
            return "";
        }
    }

    private CompletableFuture<OptionalLong> lookupXuid(String gamertag) {
        URI uri = buildUri(XUID_API_URL_PATH, DEFAULT_XUID_API_URL, "{gamertag}",
                URLEncoder.encode(gamertag, StandardCharsets.UTF_8).replace("+", "%20"));
        if (uri == null) return CompletableFuture.completedFuture(OptionalLong.empty());

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .header("User-Agent", "GravesX")
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        plugin.debugMessage("[Floodgate] No XUID for gamertag " + gamertag
                                + " (HTTP " + response.statusCode() + ")", 2);
                        return OptionalLong.empty();
                    }
                    try {
                        JsonElement xuid = JsonParser.parseString(response.body()).getAsJsonObject().get("xuid");
                        return xuid != null && xuid.isJsonPrimitive()
                                ? OptionalLong.of(xuid.getAsLong()) : OptionalLong.empty();
                    } catch (RuntimeException ignored) {
                        return OptionalLong.empty();
                    }
                })
                .exceptionally(throwable -> {
                    plugin.debugMessage("[Floodgate] XUID lookup failed for gamertag " + gamertag + ": " + throwable, 1);
                    return OptionalLong.empty();
                });
    }

    /**
     * Builds a lookup URL from a config template, replacing the placeholder or appending the value when the
     * placeholder is missing.
     *
     * @return the URL, or null if the setting is empty (lookups disabled) or not a valid http(s) URL
     */
    private URI buildUri(String configPath, String defaultTemplate, String placeholder, String value) {
        String template = plugin.getConfig().getString(configPath, defaultTemplate);
        if (template == null || template.isBlank()) return null;

        template = template.trim();
        String url = template.contains(placeholder) ? template.replace(placeholder, value) : template + value;
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) return uri;
        } catch (IllegalArgumentException ignored) {
        }
        plugin.debugMessage("[Floodgate] Invalid " + configPath + ": " + template, 1);
        return null;
    }

    private static BedrockSkin parseSkin(String body) {
        try {
            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
            String value = getString(json, "value");
            if (value == null || value.isEmpty()) return null;
            return new BedrockSkin(value, getString(json, "signature"));
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static String getString(JsonObject json, String key) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
    }
}
