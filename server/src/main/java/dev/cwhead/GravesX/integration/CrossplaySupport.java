package dev.cwhead.GravesX.integration;

import com.ranull.graves.Graves;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Classloader-isolated runtime integration for ViaVersion, Geyser, Floodgate, and Cumulus forms.
 *
 * <p>This class intentionally references only JDK, Bukkit, and GravesX types so it loads cleanly
 * with zero {@link NoClassDefFoundError} even when none of the optional crossplay plugins are
 * installed. Optional API types live exclusively inside {@link FloodgateBridge},
 * {@link GeyserBridge}, {@link ViaVersionBridge}, and {@link CumulusBridge}, which are only
 * touched after verifying the corresponding plugin is enabled.</p>
 */
public class CrossplaySupport {

    /** Minecraft 1.16 (protocol 735): first Java version with RGB hex chat colors and lodestone compasses. */
    public static final int PROTOCOL_HEX_COLORS = 735;

    /** Minecraft 1.17 (protocol 755): first Java version with vibration and dust-color-transition particles. */
    public static final int PROTOCOL_VIBRATION_PARTICLE = 755;

    /** Minecraft 1.19 (protocol 759): first Java version with recovery compass, sculk charge, and shriek particles. */
    public static final int PROTOCOL_RECOVERY_COMPASS = 759;

    /** Minecraft 1.19.4 (protocol 762): first Java version with Display / TextDisplay entities. */
    public static final int PROTOCOL_DISPLAY_ENTITIES = 762;

    /** Minecraft 1.20.5 (protocol 766): first Java version with dust pillar / modern particle data formats. */
    public static final int PROTOCOL_PARTICLE_1_20_5 = 766;

    /** Minecraft 1.21.4 (protocol 769): first Java version with trail particles and modern custom_model_data components. */
    public static final int PROTOCOL_TRAIL_PARTICLE = 769;

    /** Minecraft 1.21.5 (protocol 770): first Java version with tinted leaves particles. */
    public static final int PROTOCOL_TINTED_LEAVES = 770;

    /** Minecraft 1.21.9 (protocol 773): first Java version with vanilla Mannequin entities. */
    public static final int PROTOCOL_MANNEQUIN = 773;

    private static final Pattern LEGACY_X_HEX_PATTERN =
            Pattern.compile("(?i)§x(?:§[0-9a-f]){6}");
    private static final Pattern AMP_HEX_PATTERN =
            Pattern.compile("(?i)&#([0-9a-f]{6})");

    /**
     * Identifies which Bedrock bridge recognized a player.
     */
    public enum BedrockBackend {
        /** Recognized by Floodgate (standalone or behind a Velocity/BungeeCord proxy). */
        FLOODGATE("Floodgate"),
        /** Recognized directly by Geyser-Spigot. */
        GEYSER("Geyser");

        private final String label;

        BedrockBackend(String label) {
            this.label = label;
        }

        /**
         * Returns the human-readable backend label.
         *
         * @return backend label
         */
        public String getLabel() {
            return label;
        }
    }

    /**
     * Immutable button entry for a Bedrock Cumulus {@code SimpleForm}.
     *
     * @param label   primary button label
     * @param subtext optional secondary line shown beneath the label
     * @param onClick callback invoked when clicked (runs on Floodgate/Geyser's thread)
     */
    public record FormButton(String label, String subtext, Runnable onClick) {}

    private final Graves plugin;
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    /**
     * Constructs a new CrossplaySupport manager bound to the given Graves plugin.
     *
     * @param plugin the Graves plugin instance (may be null in standalone unit tests)
     */
    public CrossplaySupport(Graves plugin) {
        this.plugin = plugin;
    }

    /**
     * Returns whether Floodgate integration is enabled in config and the {@code floodgate} plugin is active.
     *
     * @return {@code true} if Floodgate is active
     */
    public boolean hasFloodgate() {
        return isConfigEnabled("settings.integration.floodgate.enabled", true) && isPluginEnabled("floodgate");
    }

    /**
     * Returns whether Geyser integration is enabled in config and the {@code Geyser-Spigot} plugin is active.
     *
     * @return {@code true} if Geyser-Spigot is active
     */
    public boolean hasGeyser() {
        return isConfigEnabled("settings.integration.geyser.enabled", true) && isPluginEnabled("Geyser-Spigot");
    }

    /**
     * Returns whether ViaVersion integration is enabled in config and the {@code ViaVersion} plugin is active.
     *
     * @return {@code true} if ViaVersion is active
     */
    public boolean hasViaVersion() {
        return isConfigEnabled("settings.integration.viaversion.enabled", true) && isPluginEnabled("ViaVersion");
    }

    /**
     * Returns whether either Floodgate or Geyser-Spigot is active.
     *
     * @return {@code true} if any Bedrock bridge is active
     */
    public boolean hasBedrockBridge() {
        return hasFloodgate() || hasGeyser();
    }

    /**
     * Returns whether Bedrock Cumulus forms are enabled in configuration.
     *
     * @return {@code true} if Bedrock forms are enabled
     */
    public boolean isBedrockFormsEnabled() {
        return isConfigEnabled("settings.integration.bedrock-forms.enabled", true);
    }

    /**
     * Probes every installed optional crossplay hook once and returns a concise startup status summary.
     *
     * @return human-readable startup summary
     */
    public String probeStartupStatus() {
        PluginManager pm = safePluginManager();
        if (pm == null) {
            return "Crossplay bridges unavailable (no plugin manager).";
        }

        List<String> working = new ArrayList<>();
        List<String> broken = new ArrayList<>();
        UUID probeId = new UUID(0L, 0L);

        if (hasFloodgate()) {
            probeBridge(pm, "Floodgate", "floodgate", () -> FloodgateBridge.isFloodgatePlayer(probeId), working, broken);
        }
        if (hasGeyser()) {
            probeBridge(pm, "Geyser", "Geyser-Spigot", () -> GeyserBridge.isBedrockPlayer(probeId), working, broken);
        }
        if (hasViaVersion()) {
            probeBridge(pm, "ViaVersion", "ViaVersion", () -> ViaVersionBridge.protocolVersion(probeId), working, broken);
        }
        if (hasBedrockBridge() && isBedrockFormsEnabled()) {
            try {
                if (CumulusBridge.isUsable()) {
                    working.add("Cumulus Forms");
                }
            } catch (Throwable error) {
                broken.add("Cumulus Forms (" + error.getClass().getSimpleName() + ": " + error.getMessage() + ")");
            }
        }

        if (working.isEmpty() && broken.isEmpty()) {
            return "Crossplay hooks: none installed (running in native Paper/Spigot mode).";
        }
        if (broken.isEmpty()) {
            return "Crossplay hooks active: " + String.join(", ", working) + ".";
        }
        if (working.isEmpty()) {
            return "Crossplay hooks installed but unavailable: " + String.join("; ", broken) + ".";
        }
        return "Crossplay hooks active: " + String.join(", ", working)
                + "; unavailable: " + String.join("; ", broken) + ".";
    }

    private void probeBridge(PluginManager pm,
                             String label,
                             String pluginName,
                             Runnable check,
                             List<String> working,
                             List<String> broken) {
        Plugin target = pm.getPlugin(pluginName);
        if (target == null || !target.isEnabled()) {
            return;
        }
        String version = target.getDescription().getVersion();
        try {
            check.run();
            working.add(label + " " + version);
        } catch (Throwable error) {
            broken.add(label + " " + version + " (" + error.getClass().getSimpleName() + ": " + error.getMessage() + ")");
        }
    }

    /**
     * Returns a short summary of active crossplay bridges (e.g. {@code "Floodgate + ViaVersion"} or {@code "none"}).
     *
     * @return active bridge summary
     */
    public String getSummary() {
        return formatBackends(hasFloodgate(), hasGeyser(), hasViaVersion());
    }

    /**
     * Detects which Bedrock bridge recognizes the player, checking Floodgate first (works behind proxies)
     * and falling back to Geyser-Spigot.
     *
     * @param player player to inspect
     * @return the recognizing {@link BedrockBackend}, or {@code null} for Java players
     */
    public BedrockBackend getBedrockBackend(Player player) {
        if (player == null) {
            return null;
        }
        UUID uuid = player.getUniqueId();
        boolean failed = false;

        if (hasFloodgate()) {
            try {
                if (FloodgateBridge.isFloodgatePlayer(uuid)) {
                    return BedrockBackend.FLOODGATE;
                }
            } catch (Throwable error) {
                failed = true;
                warnOnce("floodgate-check", "Floodgate lookup failed for " + player.getName(), error);
            }
        }

        if (hasGeyser()) {
            try {
                if (GeyserBridge.isBedrockPlayer(uuid)) {
                    return BedrockBackend.GEYSER;
                }
            } catch (Throwable error) {
                failed = true;
                warnOnce("geyser-check", "Geyser lookup failed for " + player.getName(), error);
            }
        }

        // Emergency fallback when a bridge errored: unlinked Floodgate players have zero-MSB UUIDs.
        if (failed && uuid.getMostSignificantBits() == 0L) {
            return BedrockBackend.FLOODGATE;
        }
        return null;
    }

    /**
     * Returns whether the given player is connected via Bedrock (Floodgate or Geyser).
     *
     * @param player player to inspect
     * @return {@code true} if Bedrock
     */
    public boolean isBedrockPlayer(Player player) {
        return getBedrockBackend(player) != null;
    }

    /**
     * Returns whether native Cumulus Bedrock forms should be used for this player.
     *
     * @param player player to inspect
     * @return {@code true} if the player is a Bedrock player and Cumulus forms are enabled and usable
     */
    public boolean shouldUseBedrockForms(Player player) {
        return player != null && isBedrockFormsEnabled() && isBedrockPlayer(player) && formsUsable();
    }

    /**
     * Normalizes a player UUID via Floodgate when available (returning the Java-linked UUID if linked).
     *
     * @param uuid raw UUID
     * @return normalized UUID, or the input UUID if unchanged
     */
    public UUID getNormalizedUUID(UUID uuid) {
        if (uuid == null || !hasFloodgate()) {
            return uuid;
        }
        try {
            return FloodgateBridge.getCorrectUniqueId(uuid);
        } catch (Throwable error) {
            warnOnce("floodgate-uuid", "Floodgate UUID normalization failed", error);
            return uuid;
        }
    }

    /**
     * Returns the player's Java protocol version from ViaVersion, or {@code -1} when ViaVersion is
     * absent or does not track the player.
     *
     * @param player player to inspect
     * @return Java protocol version number, or {@code -1}
     */
    public int getProtocolVersion(Player player) {
        if (player == null || !hasViaVersion()) {
            return -1;
        }
        return getProtocolVersion(player.getUniqueId());
    }

    /**
     * Returns a player's Java protocol version by UUID from ViaVersion, or {@code -1} when unavailable.
     *
     * @param uuid player UUID
     * @return Java protocol version number, or {@code -1}
     */
    public int getProtocolVersion(UUID uuid) {
        if (uuid == null || !hasViaVersion()) {
            return -1;
        }
        try {
            return ViaVersionBridge.protocolVersion(uuid);
        } catch (Throwable error) {
            warnOnce("viaversion-version", "ViaVersion protocol lookup failed for " + uuid, error);
            return -1;
        }
    }

    /**
     * Returns the human-readable client protocol name from ViaVersion, or {@code null} when unavailable.
     *
     * @param player player to inspect
     * @return protocol version name (e.g. {@code "1.21.4"}), or {@code null}
     */
    public String getProtocolName(Player player) {
        if (player == null || !hasViaVersion()) {
            return null;
        }
        try {
            return ViaVersionBridge.protocolName(player.getUniqueId());
        } catch (Throwable error) {
            warnOnce("viaversion-name", "ViaVersion version name lookup failed for " + player.getName(), error);
            return null;
        }
    }

    /**
     * Checks whether the given Java protocol supports RGB hex colors (Minecraft 1.16+).
     *
     * @param protocol protocol version ({@code <= 0} treated as native/modern)
     * @return {@code true} if hex colors are supported
     */
    public static boolean supportsHexColors(int protocol) {
        return protocol <= 0 || protocol >= PROTOCOL_HEX_COLORS;
    }

    /**
     * Checks whether the given Java protocol supports Display / TextDisplay entities (Minecraft 1.19.4+).
     *
     * @param protocol protocol version ({@code <= 0} treated as native/modern)
     * @return {@code true} if Display entities are supported
     */
    public static boolean supportsDisplayEntities(int protocol) {
        return protocol <= 0 || protocol >= PROTOCOL_DISPLAY_ENTITIES;
    }

    /**
     * Checks whether the given Java protocol supports modern custom_model_data components (Minecraft 1.21.4+).
     *
     * @param protocol protocol version ({@code <= 0} treated as native/modern)
     * @return {@code true} if modern custom_model_data components are supported
     */
    public static boolean supportsCustomModelDataComponents(int protocol) {
        return protocol <= 0 || protocol >= PROTOCOL_TRAIL_PARTICLE;
    }

    /**
     * Returns the minimum Java protocol version required for a modern particle type, or {@code 0} if
     * broadly supported across legacy and modern versions.
     *
     * @param particleName particle enum name (e.g. {@code "TRAIL"}, {@code "SCULK_CHARGE"})
     * @return minimum Java protocol number, or {@code 0}
     */
    public static int minimumProtocolForParticle(String particleName) {
        if (particleName == null || particleName.isBlank()) {
            return 0;
        }
        return switch (particleName.trim().toUpperCase(Locale.ROOT)) {
            case "TINTED_LEAVES" -> PROTOCOL_TINTED_LEAVES;
            case "TRAIL" -> PROTOCOL_TRAIL_PARTICLE;
            case "BLOCK_CRUMBLE", "DUST_PILLAR", "GUST", "SMALL_GUST", "OMINOUS_SPAWNING", "RAID_OMEN",
                 "TRIAL_OMEN", "TRIAL_SPAWNER_DETECTION", "TRIAL_SPAWNER_DETECTION_OMINOUS", "VAULT_CONNECTION",
                 "INFESTED", "ITEM_COBWEB" -> PROTOCOL_PARTICLE_1_20_5;
            case "SCULK_CHARGE", "SCULK_CHARGE_POP", "SCULK_SOUL", "SHRIEK", "SONIC_BOOM" -> PROTOCOL_RECOVERY_COMPASS;
            case "VIBRATION", "DUST_COLOR_TRANSITION", "ELECTRIC_SPARK", "GLOW", "GLOW_SQUID_INK",
                 "SCRAPE", "WAX_ON", "WAX_OFF", "SPORE_BLOSSOM_AIR", "FALLING_SPORE_BLOSSOM" -> PROTOCOL_VIBRATION_PARTICLE;
            default -> 0;
        };
    }

    /**
     * Checks whether a Java protocol version supports the named particle without data/packet issues.
     *
     * @param protocol     Java protocol version ({@code <= 0} treated as native/modern)
     * @param particleName particle enum name
     * @return {@code true} if supported
     */
    public static boolean supportsParticle(int protocol, String particleName) {
        if (protocol <= 0) {
            return true;
        }
        int required = minimumProtocolForParticle(particleName);
        return required <= 0 || protocol >= required;
    }

    /**
     * Checks whether a player's client protocol supports the given particle.
     *
     * @param player   player to inspect
     * @param particle particle to check
     * @return {@code true} if supported
     */
    public boolean supportsParticle(Player player, Particle particle) {
        if (player == null || particle == null) {
            return true;
        }
        if (isBedrockPlayer(player)) {
            // Geyser translates standard particles, but very new data-bearing particles can drop cleanly to fallback
            return minimumProtocolForParticle(particle.name()) < PROTOCOL_PARTICLE_1_20_5;
        }
        return supportsParticle(getProtocolVersion(player), particle.name());
    }

    /**
     * Checks whether a player supports RGB hex chat colors.
     *
     * @param player player to inspect
     * @return {@code true} if hex colors are supported
     */
    public boolean supportsHexColors(Player player) {
        if (player == null) {
            return true;
        }
        return !isBedrockPlayer(player) && supportsHexColors(getProtocolVersion(player));
    }

    /**
     * Checks whether a player supports Display / TextDisplay entities natively.
     *
     * @param player player to inspect
     * @return {@code true} if supported
     */
    public boolean supportsDisplayEntities(Player player) {
        if (player == null) {
            return true;
        }
        return !isBedrockPlayer(player) && supportsDisplayEntities(getProtocolVersion(player));
    }

    /**
     * Returns a protocol-safe particle name for older ViaVersion clients when a modern particle is configured.
     *
     * @param particleName configured particle enum name
     * @param protocol     client protocol version ({@code <= 0} treated as native/modern)
     * @return {@code particleName} if supported, otherwise a safe universally supported fallback ({@code "FLAME"})
     */
    public static String fallbackParticleName(String particleName, int protocol) {
        if (particleName == null || particleName.isBlank()) {
            return "FLAME";
        }
        if (supportsParticle(protocol, particleName)) {
            return particleName;
        }
        return "FLAME";
    }

    /**
     * Checks whether Cumulus forms can be instantiated when a Bedrock bridge is active.
     *
     * @return {@code true} if Cumulus is usable
     */
    public boolean formsUsable() {
        if (!hasBedrockBridge()) {
            return false;
        }
        try {
            return CumulusBridge.isUsable();
        } catch (Throwable error) {
            warnOnce("cumulus-probe", "Cumulus forms are unavailable; falling back to chest GUI", error);
            return false;
        }
    }

    /**
     * Sends a Cumulus {@code SimpleForm} to a Bedrock player via Floodgate or Geyser.
     *
     * <p>Note: Cumulus callbacks execute on Floodgate/Geyser's thread; callers touching Bukkit
     * world/entity/inventory state must dispatch back onto {@code plugin.getSchedulerManager().execute(player, ...)}.</p>
     *
     * @param player  Bedrock player recipient
     * @param title   form title
     * @param content form header body text
     * @param buttons ordered list of buttons
     * @param onClose optional callback invoked if the player closes the form
     * @return {@code true} if the form was dispatched
     */
    public boolean sendSimpleForm(Player player,
                                  String title,
                                  String content,
                                  List<FormButton> buttons,
                                  Runnable onClose) {
        if (player == null || !hasBedrockBridge()) {
            return false;
        }
        try {
            return CumulusBridge.sendSimpleForm(this, player, title, content, buttons, onClose);
        } catch (Throwable error) {
            warnOnce("cumulus-simple", "Could not send SimpleForm to " + player.getName(), error);
            return false;
        }
    }

    /**
     * Sends a Cumulus {@code ModalForm} (two-button confirmation dialog) to a Bedrock player.
     *
     * @param player   Bedrock player recipient
     * @param title    dialog title
     * @param content  dialog message body
     * @param yesLabel first/confirm button label
     * @param noLabel  second/cancel button label
     * @param onYes    callback invoked when the first button is clicked
     * @param onNo     optional callback invoked when the second button is clicked or dialog is closed
     * @return {@code true} if the form was dispatched
     */
    public boolean sendModalForm(Player player,
                                 String title,
                                 String content,
                                 String yesLabel,
                                 String noLabel,
                                 Runnable onYes,
                                 Runnable onNo) {
        if (player == null || !hasBedrockBridge()) {
            return false;
        }
        try {
            return CumulusBridge.sendModalForm(this, player, title, content, yesLabel, noLabel, onYes, onNo);
        } catch (Throwable error) {
            warnOnce("cumulus-modal", "Could not send ModalForm to " + player.getName(), error);
            return false;
        }
    }

    /**
     * Produces a concise description of a player's client (Bedrock device/input or Java ViaVersion protocol).
     *
     * @param player player to describe
     * @return human-readable client summary
     */
    public String describeClient(Player player) {
        if (player == null) {
            return "Unknown";
        }
        BedrockBackend backend = getBedrockBackend(player);
        if (backend != null) {
            String[] info = new String[]{null, null};
            try {
                info = (backend == BedrockBackend.FLOODGATE)
                        ? FloodgateBridge.clientInfo(player.getUniqueId())
                        : GeyserBridge.clientInfo(player.getUniqueId());
            } catch (Throwable ignored) {
            }
            return formatClientDescription(backend, info[0], info[1], -1, null);
        }
        return formatClientDescription(null, null, null, getProtocolVersion(player), getProtocolName(player));
    }

    /**
     * Downgrades Bungee/Bukkit {@code §x§r§r§g§g§b§b} and {@code &#rrggbb} hex codes to nearest
     * 16-color legacy {@code §} codes for Bedrock forms and pre-1.16 Java clients.
     *
     * @param text input text (nullable)
     * @return text with hex sequences converted to standard legacy color codes
     */
    public static String downgradeLegacyHex(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String out = text;

        Matcher xMatcher = LEGACY_X_HEX_PATTERN.matcher(out);
        StringBuilder sb = new StringBuilder();
        while (xMatcher.find()) {
            String seq = xMatcher.group();
            // Extract 6 hex chars from §x§r§r§g§g§b§b
            String hex = "" + seq.charAt(3) + seq.charAt(5) + seq.charAt(7)
                    + seq.charAt(9) + seq.charAt(11) + seq.charAt(13);
            xMatcher.appendReplacement(sb, Matcher.quoteReplacement("§" + nearestLegacyCode(hex)));
        }
        xMatcher.appendTail(sb);
        out = sb.toString();

        Matcher ampMatcher = AMP_HEX_PATTERN.matcher(out);
        sb = new StringBuilder();
        while (ampMatcher.find()) {
            String hex = ampMatcher.group(1);
            ampMatcher.appendReplacement(sb, Matcher.quoteReplacement("§" + nearestLegacyCode(hex)));
        }
        ampMatcher.appendTail(sb);
        return sb.toString();
    }

    private static final int[][] LEGACY_RGB = {
            {'0', 0x00, 0x00, 0x00},
            {'1', 0x00, 0x00, 0xAA},
            {'2', 0x00, 0xAA, 0x00},
            {'3', 0x00, 0xAA, 0xAA},
            {'4', 0xAA, 0x00, 0x00},
            {'5', 0xAA, 0x00, 0xAA},
            {'6', 0xFF, 0xAA, 0x00},
            {'7', 0xAA, 0xAA, 0xAA},
            {'8', 0x55, 0x55, 0x55},
            {'9', 0x55, 0x55, 0xFF},
            {'a', 0x55, 0xFF, 0x55},
            {'b', 0x55, 0xFF, 0xFF},
            {'c', 0xFF, 0x55, 0x55},
            {'d', 0xFF, 0x55, 0xFF},
            {'e', 0xFF, 0xFF, 0x55},
            {'f', 0xFF, 0xFF, 0xFF}
    };

    private static char nearestLegacyCode(String hex) {
        try {
            int r = Integer.parseInt(hex.substring(0, 2), 16);
            int g = Integer.parseInt(hex.substring(2, 4), 16);
            int b = Integer.parseInt(hex.substring(4, 6), 16);
            char best = 'f';
            long bestDist = Long.MAX_VALUE;
            for (int[] c : LEGACY_RGB) {
                long dr = r - c[1];
                long dg = g - c[2];
                long db = b - c[3];
                long dist = dr * dr + dg * dg + db * db;
                if (dist < bestDist) {
                    bestDist = dist;
                    best = (char) c[0];
                }
            }
            return best;
        } catch (NumberFormatException ignored) {
            return 'f';
        }
    }

    /**
     * Formats a Cumulus button label with optional dimmed second-line subtext.
     *
     * @param label   primary button line
     * @param subtext optional second line (nullable/blank omitted)
     * @return combined button label
     */
    public static String formatButtonLabel(String label, String subtext) {
        String main = label != null ? label : "";
        String extra = subtext != null ? subtext.trim() : "";
        if (extra.isEmpty()) {
            return main;
        }
        String styled = extra.startsWith("§") ? extra : "§7" + extra;
        return main + "\n" + styled;
    }

    /**
     * Formats an active backend summary string.
     *
     * @param floodgate  whether Floodgate is enabled
     * @param geyser     whether Geyser is enabled
     * @param viaVersion whether ViaVersion is enabled
     * @return formatted summary (e.g. {@code "Floodgate + Geyser + ViaVersion"} or {@code "none"})
     */
    public static String formatBackends(boolean floodgate, boolean geyser, boolean viaVersion) {
        List<String> active = new ArrayList<>(3);
        if (floodgate) active.add("Floodgate");
        if (geyser) active.add("Geyser");
        if (viaVersion) active.add("ViaVersion");
        return active.isEmpty() ? "none" : String.join(" + ", active);
    }

    /**
     * Formats a human-readable client summary string.
     *
     * @param backend      Bedrock backend, or {@code null} for Java
     * @param device       optional Bedrock device OS
     * @param inputMode    optional Bedrock input mode
     * @param protocol     Java protocol version ({@code <= 0} if unknown)
     * @param protocolName optional Java protocol version name
     * @return formatted client description
     */
    public static String formatClientDescription(BedrockBackend backend,
                                                 String device,
                                                 String inputMode,
                                                 int protocol,
                                                 String protocolName) {
        if (backend != null) {
            List<String> parts = new ArrayList<>(3);
            parts.add(backend.getLabel());
            String cleanDevice = cleanToken(device);
            String cleanInput = cleanToken(inputMode);
            if (cleanDevice != null) parts.add(cleanDevice);
            if (cleanInput != null) parts.add(cleanInput);
            return "Bedrock (" + String.join(", ", parts) + ")";
        }
        String name = cleanToken(protocolName);
        if (name != null && protocol > 0) {
            return "Java (" + name + " / protocol " + protocol + ")";
        }
        if (protocol > 0) {
            return "Java (protocol " + protocol + ")";
        }
        return "Java";
    }

    private static String cleanToken(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || "UNKNOWN".equalsIgnoreCase(trimmed)) {
            return null;
        }
        return trimmed;
    }

    void warnOnce(String key, String message, Throwable error) {
        if (!warned.add(key) || plugin == null) {
            return;
        }
        if (error == null) {
            plugin.getLogger().warning("[Crossplay] " + message);
        } else {
            plugin.getLogger().warning("[Crossplay] " + message + ": " + error);
        }
    }

    private boolean isConfigEnabled(String path, boolean defaultValue) {
        if (plugin == null) {
            return defaultValue;
        }
        try {
            return plugin.getConfig().getBoolean(path, defaultValue);
        } catch (Throwable ignored) {
            return defaultValue;
        }
    }

    private PluginManager safePluginManager() {
        try {
            if (plugin != null && plugin.getServer() != null) {
                return plugin.getServer().getPluginManager();
            }
            return Bukkit.getPluginManager();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private boolean isPluginEnabled(String name) {
        PluginManager pm = safePluginManager();
        if (pm == null) {
            return false;
        }
        try {
            return pm.isPluginEnabled(name);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
