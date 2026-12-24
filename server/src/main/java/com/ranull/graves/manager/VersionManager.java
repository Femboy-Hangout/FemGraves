package com.ranull.graves.manager;

import dev.cwhead.GravesX.compatibility.CompatibilityParticleEnum;
import dev.cwhead.GravesX.exception.GravesXIllegalArgumentException;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.potion.PotionEffectType;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Manages version-specific functionality for the Graves plugin.
 */
public class VersionManager {
    private static final Pattern LEGACY_NMS_PACKAGE_PATTERN = Pattern.compile("(?i)^v\\d+_\\d+_R\\d+$");
    private static final Pattern MC_PARENS_PATTERN = Pattern.compile("\\(MC:\\s*(\\d+)\\.(\\d+)(?:\\.(\\d+))?");
    private static final Pattern SEMVER_PREFIX_PATTERN = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?");
    /**
     * The version of the server or plugin.
     * <p>
     * This {@link String} holds the version information, which is used to check compatibility and feature availability.
     * </p>
     */
    private final String version;

    /**
     * Indicates whether the configuration contains specific settings or features.
     * <p>
     * This {@code boolean} flag shows if certain configuration settings or features are present in the plugin's configuration.
     * </p>
     */
    private final boolean hasConfigContains;

    /**
     * Indicates whether the API version is present or supported.
     * <p>
     * This {@code boolean} flag indicates if the API version information is available and supported by the server or plugin.
     * </p>
     */
    private final boolean hasAPIVersion;

    /**
     * Indicates whether block data is supported.
     * <p>
     * This {@code boolean} flag indicates if the server or plugin supports block data manipulation or retrieval.
     * </p>
     */
    private final boolean hasBlockData;

    /**
     * Indicates whether persistent data is supported.
     * <p>
     * This {@code boolean} flag shows if the server or plugin supports the use of persistent data containers.
     * </p>
     */
    private final boolean hasPersistentData;

    /**
     * Indicates whether scoreboard tags are supported.
     * <p>
     * This {@code boolean} flag indicates if the server or plugin supports scoreboard tags for entities.
     * </p>
     */
    private final boolean hasScoreboardTags;

    /**
     * Indicates whether hex color codes are supported.
     * <p>
     * This {@code boolean} flag shows if the server or plugin supports hexadecimal color codes for text or other elements.
     * </p>
     */
    private final boolean hasHexColors;

    /**
     * Indicates whether compass meta data is supported.
     * <p>
     * This {@code boolean} flag indicates if the server or plugin supports compass meta data functionality.
     * </p>
     */
    private final boolean hasCompassMeta;

    /**
     * Indicates whether hand swing actions are supported.
     * <p>
     * This {@code boolean} flag shows if the server or plugin supports actions related to hand swings.
     * </p>
     */
    private final boolean hasSwingHand;

    /**
     * Indicates whether world height data is supported.
     * <p>
     * This {@code boolean} flag indicates if the server or plugin supports retrieving or managing world height information.
     * </p>
     */
    private final boolean hasWorldHeight;

    /**
     * Indicates whether a second hand item is supported.
     * <p>
     * This {@code boolean} flag shows if the server or plugin supports having items in a second hand slot.
     * </p>
     */
    private final boolean hasSecondHand;

    /**
     * Indicates whether curse enchantments are supported.
     * <p>
     * This {@code boolean} flag indicates if the server or plugin supports curse enchantments on items.
     * </p>
     */
    private final boolean hasEnchantmentCurse;

    /**
     * Indicates whether particle effects are supported.
     * <p>
     * This {@code boolean} flag shows if the server or plugin supports particle effects for visual effects or gameplay.
     * </p>
     */
    private final boolean hasParticle;

    /**
     * Indicates whether the server or plugin is based on the Bukkit API.
     * <p>
     * This {@code boolean} flag shows if the server or plugin is using the Bukkit API.
     * </p>
     */
    private boolean isBukkit;

    /**
     * Indicates whether the server or plugin is based on Mohist.
     * <p>
     * This {@code boolean} flag shows if the server or plugin is using Mohist, a server software that combines Bukkit and Forge.
     * </p>
     */
    private boolean isMohist;

    /**
     * Indicates whether the server or plugin is based on Paper.
     * <p>
     * This {@code boolean} flag shows if the server or plugin is using Paper.
     * </p>
     */
    private boolean isPaper;

    /**
     * Indicates whether the server or plugin is based on Folia.
     * <p>
     * This {@code boolean} flag shows if the server or plugin is using Folia.
     * </p>
     */
    private boolean isFolia;

    /**
     * Indicates whether the plugin is running post 1.20.5.
     * <p>
     * This {@code boolean} flag shows if the plugin is running on post 1.20.5.
     * </p>
     */
    private final boolean isPost1_20_5;

    /**
     * Indicates whether the plugin is running post 1.20.9.
     * <p>
     * This {@code boolean} flag shows if the plugin is running on post 1.20.9.
     * </p>
     */
    private final boolean isPost1_21_9;

    /**
     * Indicates whether the server is older than 1.20.5/1.20.6.
     * <p>
     * This {@code boolean} flag shows if the server or plugin is older than 1.20.5/1.20.6.
     * </p>
     */
    private boolean isLegacyVersion;

    /**
     * Indicates whether the server has text displays.
     */
    private final boolean hasTextDisplays;

    /**
     * Parsed Minecraft version components {@code [major, minor, patch]}, or {@code null} when unavailable.
     */
    private final int[] parsedMinecraftVersion;

    /**
     * Normalized Minecraft version string (for example {@code "26.4.1"} or {@code "1.21.11"}), or {@code null}.
     */
    private final String minecraftVersion;

    /**
     * Initializes a new instance of the VersionManager class.
     */
    public VersionManager() {
        this(
                detectServerVersion(),
                safeGetBukkitVersion(),
                detectLegacyPackage(),
                detectFolia(),
                detectMohist(),
                detectPaper(),
                detectSpigot()
        );
    }

    /**
     * Package-private constructor for deterministic unit tests across Minecraft versions and platforms.
     */
    VersionManager(String version,
                   String bukkitVersion,
                   boolean legacyVersion,
                   boolean folia,
                   boolean mohist,
                   boolean paper,
                   boolean spigot) {
        this.version = version != null ? version : "";
        this.isLegacyVersion = legacyVersion;
        this.parsedMinecraftVersion = parseMinecraftVersion(bukkitVersion, this.version);
        this.minecraftVersion = formatMinecraftVersion(this.parsedMinecraftVersion);

        this.isFolia = folia;
        this.isMohist = mohist;
        this.isPaper = paper || folia;
        // Paper 26.4+ removes org.spigotmc.SpigotConfig; Paper/Folia are never plain CraftBukkit.
        this.isBukkit = !this.isPaper && !this.isFolia && !spigot;

        // TODO(2027.4.9.1): Remove pre-1.20 capability flags and simplify feature detection; retain 1.20+ gates.
        if (this.parsedMinecraftVersion != null) {
            this.hasConfigContains = isAtLeast(1, 10, 0);
            this.hasAPIVersion = isAtLeast(1, 13, 0);
            this.hasBlockData = isAtLeast(1, 13, 0);
            this.hasPersistentData = isAtLeast(1, 14, 0);
            this.hasScoreboardTags = isAtLeast(1, 11, 0);
            this.hasHexColors = isAtLeast(1, 16, 0) && !isBukkit();
            this.hasCompassMeta = isAtLeast(1, 16, 2) || (isAtLeast(1, 16, 0) && !this.version.matches("(?i)v1_16_R1"));
            this.hasSwingHand = isAtLeast(1, 16, 0);
            this.hasWorldHeight = isAtLeast(1, 17, 0);
            this.hasSecondHand = isAtLeast(1, 9, 0);
            this.hasEnchantmentCurse = isAtLeast(1, 11, 0);
            this.hasParticle = isAtLeast(1, 9, 0);
            this.isPost1_20_5 = isAtLeast(1, 20, 5);
            this.isPost1_21_9 = isAtLeast(1, 21, 9);
            this.hasTextDisplays = isAtLeast(1, 19, 4);
        } else {
            this.hasConfigContains = !is_v1_7() && !is_v1_8() && !is_v1_9();
            this.hasAPIVersion = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11() && !is_v1_12();
            this.hasBlockData = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11() && !is_v1_12();
            this.hasPersistentData = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11() && !is_v1_12()
                    && !is_v1_13();
            this.hasScoreboardTags = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10();
            this.hasHexColors = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11() && !is_v1_12()
                    && !is_v1_13() && !is_v1_14() && !is_v1_15() && !isBukkit();
            this.hasCompassMeta = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11()
                    && !is_v1_12() && !is_v1_13() && !is_v1_14() && !is_v1_15()
                    && !this.version.matches("(?i)v1_16_R1");
            this.hasSwingHand = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11() && !is_v1_12()
                    && !is_v1_13() && !is_v1_14() && !is_v1_15();
            this.hasWorldHeight = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11() && !is_v1_12()
                    && !is_v1_13() && !is_v1_14() && !is_v1_15() && !is_v1_16();
            this.hasSecondHand = !is_v1_7() && !is_v1_8();
            this.hasEnchantmentCurse = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10();
            this.hasParticle = !is_v1_7() && !is_v1_8();
            this.isPost1_20_5 = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11() && !is_v1_12()
                    && !is_v1_13() && !is_v1_14() && !is_v1_15() && !is_v1_16() && !is_v1_17() && !is_v1_18() && !is_v1_19() && !is_v1_20();
            this.isPost1_21_9 = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11() && !is_v1_12()
                    && !is_v1_13() && !is_v1_14() && !is_v1_15() && !is_v1_16() && !is_v1_17() && !is_v1_18() && !is_v1_19() && !is_v1_20() && !is_v1_21();
            this.hasTextDisplays = !is_v1_7() && !is_v1_8() && !is_v1_9() && !is_v1_10() && !is_v1_11() && !is_v1_12()
                    && !is_v1_13() && !is_v1_14() && !is_v1_15() && !is_v1_16() && !is_v1_17() && !is_v1_18()
                    && !this.version.matches("(?i)v1_19_R1|v1_19_R2");
        }
    }

    private static boolean hasClass(String className) {
        try {
            Class.forName(className, false, VersionManager.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError ignored) {
            return false;
        }
    }

    private static boolean detectFolia() {
        return hasClass("io.papermc.paper.threadedregions.RegionizedServer");
    }

    private static boolean detectMohist() {
        return hasClass("com.mohistmc.config.MohistConfigUtil");
    }

    private static boolean detectPaper() {
        return hasClass("io.papermc.paper.ServerBuildInfo")
                || hasClass("io.papermc.paper.configuration.GlobalConfiguration")
                || hasClass("io.papermc.paper.configuration.ServerConfiguration")
                || hasClass("io.papermc.paper.configuration.Configuration")
                || hasClass("com.destroystokyo.paper.PaperConfig");
    }

    private static boolean detectSpigot() {
        return hasClass("org.spigotmc.SpigotConfig")
                || hasClass("org.bukkit.Server$Spigot");
    }

    private static boolean detectLegacyPackage() {
        try {
            String[] parts = Bukkit.getServer().getClass().getPackage().getName().split("\\.");
            return parts.length > 3 && LEGACY_NMS_PACKAGE_PATTERN.matcher(parts[3]).matches();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String detectServerVersion() {
        try {
            String[] parts = Bukkit.getServer().getClass().getPackage().getName().split("\\.");
            if (parts.length > 3 && LEGACY_NMS_PACKAGE_PATTERN.matcher(parts[3]).matches()) {
                return parts[3];
            }
            return Bukkit.getServer().getVersion();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String safeGetBukkitVersion() {
        try {
            return Bukkit.getServer().getBukkitVersion();
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Parses a Minecraft semantic version from {@code Bukkit#getBukkitVersion()} or {@code Bukkit#getVersion()}.
     * Supports both classic {@code 1.x.y} versions (e.g. {@code 1.21.11-R0.1-SNAPSHOT}) and
     * year-based {@code 26.x.y} versions (e.g. {@code 26.3-R0.1-SNAPSHOT}, {@code 26.4.1-R0.1-SNAPSHOT}).
     *
     * @param bukkitVersion the Bukkit version string (nullable)
     * @param serverVersion the server implementation version string (nullable)
     * @return a 3-element {@code [major, minor, patch]} array, or {@code null} if not parseable
     */
    public static int[] parseMinecraftVersion(String bukkitVersion, String serverVersion) {
        if (bukkitVersion != null && !bukkitVersion.isBlank()) {
            Matcher m = SEMVER_PREFIX_PATTERN.matcher(bukkitVersion.trim());
            if (m.find()) {
                return toVersionTriple(m);
            }
        }
        if (serverVersion != null && !serverVersion.isBlank()) {
            Matcher mc = MC_PARENS_PATTERN.matcher(serverVersion);
            if (mc.find()) {
                return toVersionTriple(mc);
            }
            Matcher prefix = SEMVER_PREFIX_PATTERN.matcher(serverVersion.trim());
            if (prefix.find()) {
                return toVersionTriple(prefix);
            }
        }
        return null;
    }

    private static int[] toVersionTriple(Matcher m) {
        int major = Integer.parseInt(m.group(1));
        int minor = Integer.parseInt(m.group(2));
        int patch = (m.group(3) != null && !m.group(3).isEmpty()) ? Integer.parseInt(m.group(3)) : 0;
        return new int[]{major, minor, patch};
    }

    private static String formatMinecraftVersion(int[] parts) {
        if (parts == null || parts.length < 3) {
            return null;
        }
        return parts[2] > 0 ? parts[0] + "." + parts[1] + "." + parts[2] : parts[0] + "." + parts[1];
    }

    /**
     * Compares two {@code [major, minor, patch]} version triples.
     *
     * @param left  first version triple
     * @param right second version triple
     * @return negative if {@code left < right}, zero if equal, positive if {@code left > right}
     */
    public static int compareMinecraftVersion(int[] left, int[] right) {
        if (left == null && right == null) return 0;
        if (left == null) return -1;
        if (right == null) return 1;
        int cmp = Integer.compare(left[0], right[0]);
        if (cmp != 0) return cmp;
        cmp = Integer.compare(left[1], right[1]);
        if (cmp != 0) return cmp;
        return Integer.compare(left[2], right[2]);
    }

    /**
     * Returns the parsed Minecraft version string (e.g. {@code "26.4.1"} or {@code "26.3"}), or {@link #getVersion()}
     * if semantic parsing was unavailable.
     *
     * @return the Minecraft version string
     */
    public String getMinecraftVersion() {
        return minecraftVersion != null ? minecraftVersion : version;
    }

    /**
     * Returns the parsed major Minecraft version number (e.g. {@code 26} or {@code 1}), or {@code -1} if unknown.
     *
     * @return major version number or {@code -1}
     */
    public int getMajorVersion() {
        return parsedMinecraftVersion != null ? parsedMinecraftVersion[0] : -1;
    }

    /**
     * Returns the parsed minor Minecraft version number (e.g. {@code 4} for {@code 26.4.1}), or {@code -1} if unknown.
     *
     * @return minor version number or {@code -1}
     */
    public int getMinorVersion() {
        return parsedMinecraftVersion != null ? parsedMinecraftVersion[1] : -1;
    }

    /**
     * Returns the parsed patch Minecraft version number (e.g. {@code 1} for {@code 26.4.1}), or {@code -1} if unknown.
     *
     * @return patch version number or {@code -1}
     */
    public int getPatchVersion() {
        return parsedMinecraftVersion != null ? parsedMinecraftVersion[2] : -1;
    }

    /**
     * Checks whether the running server is at least the specified Minecraft version.
     *
     * @param major major version (e.g. {@code 26} or {@code 1})
     * @param minor minor version (e.g. {@code 4} or {@code 21})
     * @param patch patch version (e.g. {@code 1} or {@code 9})
     * @return {@code true} if the parsed server version is {@code >= major.minor.patch}
     */
    public boolean isAtLeast(int major, int minor, int patch) {
        if (parsedMinecraftVersion == null) {
            return false;
        }
        return compareMinecraftVersion(parsedMinecraftVersion, new int[]{major, minor, patch}) >= 0;
    }

    /**
     * Retrieves the server version.
     *
     * @return The server version string.
     */
    public String getVersion() {
        return version;
    }

    /**
     * Checks if the server is running on Bukkit versions older than 1.20.5/1.20.6.
     *
     * @return True if the server is running on versions of Bukkit if older than 1.20.5/1.20.6.
     */
    public boolean isLegacyVersion() {
        try {
            return isLegacyVersion;
        } catch (NullPointerException e) {
            return false;
        }
    }

    /**
     * Checks if the server is running on Bukkit.
     *
     * @return True if the server is running on Bukkit, otherwise false.
     */
    public boolean isBukkit() {
        return isBukkit;
    }

    public boolean isPaper() {
        return isPaper;
    }

    /**
     * Checks if the server is running on Mohist.
     *
     * @return True if the server is running on Mohist, otherwise false.
     */
    public boolean isMohist() {
        return isMohist;
    }

    /**
     * Checks if the server is running on Folia.
     *
     * @return True if the server is running on Folia, otherwise false.
     */
    public boolean isFolia() {
        return isFolia;
    }

    /**
     * Checks if the server version has the config contains method.
     *
     * @return True if the server version has the config contains method, otherwise false.
     */
    public boolean hasConfigContains() {
        return hasConfigContains;
    }

    /**
     * Checks if the server version has the API version.
     *
     * @return True if the server version has the API version, otherwise false.
     */
    public boolean hasAPIVersion() {
        return hasAPIVersion;
    }

    /**
     * Checks if the server version has block data support.
     *
     * @return True if the server version has block data support, otherwise false.
     */
    public boolean hasBlockData() {
        return hasBlockData;
    }

    /**
     * Checks if the server version has persistent data support.
     *
     * @return True if the server version has persistent data support, otherwise false.
     */
    public boolean hasPersistentData() {
        return hasPersistentData;
    }

    /**
     * Checks if the server version has scoreboard tags support.
     *
     * @return True if the server version has scoreboard tags support, otherwise false.
     */
    public boolean hasScoreboardTags() {
        return hasScoreboardTags;
    }

    /**
     * Checks if the server version has hex color support.
     *
     * @return True if the server version has hex color support, otherwise false.
     */
    public boolean hasHexColors() {
        return hasHexColors;
    }

    /**
     * Checks if the server version has compass meta support.
     *
     * @return True if the server version has compass meta support, otherwise false.
     */
    public boolean hasCompassMeta() {
        return hasCompassMeta;
    }

    /**
     * Checks if the server version has swing hand support.
     *
     * @return True if the server version has swing hand support, otherwise false.
     */
    public boolean hasSwingHand() {
        return hasSwingHand;
    }

    /**
     * Checks if the server version has min height support.
     *
     * @return True if the server version has min height support, otherwise false.
     */
    public boolean hasMinHeight() {
        return hasWorldHeight;
    }

    /**
     * Checks if the server version has second hand support.
     *
     * @return True if the server version has second hand support, otherwise false.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean hasSecondHand() {
        return hasSecondHand;
    }

    /**
     * Checks if the server version has enchantment curse support.
     *
     * @return True if the server version has enchantment curse support, otherwise false.
     */
    public boolean hasEnchantmentCurse() {
        return hasEnchantmentCurse;
    }

    /**
     * Checks if the server version has particle support.
     *
     * @return True if the server version has particle support, otherwise false.
     */
    public boolean hasParticle() {
        return hasParticle;
    }

    /**
     * Checks if the server version is 1.7.
     *
     * @return True if the server version is 1.7, otherwise false.
     * @deprecated Legacy Minecraft 1.7 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    // TODO(2027.4.9.1): Remove version checks for 1.7–1.19 after the minimum becomes 1.20.
    public boolean is_v1_7() {
        return version.matches("(?i)v1_7_R1|v1_7_R2|v1_7_R3|v1_7_R4");
    }

    /**
     * Checks if the server version is 1.8.
     *
     * @return True if the server version is 1.8, otherwise false.
     * @deprecated Legacy Minecraft 1.8 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_8() {
        return version.matches("(?i)v1_8_R1|v1_8_R2|v1_8_R3");
    }

    /**
     * Checks if the server version is 1.9.
     *
     * @return True if the server version is 1.9, otherwise false.
     * @deprecated Legacy Minecraft 1.9 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_9() {
        return version.matches("(?i)v1_9_R1|v1_9_R2");
    }

    /**
     * Checks if the server version is 1.10.
     *
     * @return True if the server version is 1.10, otherwise false.
     * @deprecated Legacy Minecraft 1.10 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_10() {
        return version.matches("(?i)v1_10_R1");
    }

    /**
     * Checks if the server version is 1.11.
     *
     * @return True if the server version is 1.11, otherwise false.
     * @deprecated Legacy Minecraft 1.11 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_11() {
        return version.matches("(?i)v1_11_R1");
    }

    /**
     * Checks if the server version is 1.12.
     *
     * @return True if the server version is 1.12, otherwise false.
     * @deprecated Legacy Minecraft 1.12 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_12() {
        return version.matches("(?i)v1_12_R1");
    }

    /**
     * Checks if the server version is 1.13.
     *
     * @return True if the server version is 1.13, otherwise false.
     * @deprecated Legacy Minecraft 1.13 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_13() {
        return version.matches("(?i)v1_13_R1|v1_13_R2");
    }

    /**
     * Checks if the server version is 1.14.
     *
     * @return True if the server version is 1.14, otherwise false.
     * @deprecated Legacy Minecraft 1.14 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_14() {
        return version.matches("(?i)v1_14_R1");
    }

    /**
     * Checks if the server version is 1.15.
     *
     * @return True if the server version is 1.15, otherwise false.
     * @deprecated Legacy Minecraft 1.15 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_15() {
        return version.matches("(?i)v1_15_R1");
    }

    /**
     * Checks if the server version is 1.16.
     *
     * @return True if the server version is 1.16, otherwise false.
     * @deprecated Legacy Minecraft 1.16 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_16() {
        return version.matches("(?i)v1_16_R1|v1_16_R2|v1_16_R3");
    }

    /**
     * Checks if the server version is 1.17.
     *
     * @return True if the server version is 1.17, otherwise false.
     * @deprecated Legacy Minecraft 1.17 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_17() {
        return version.matches("(?i)v1_17_R1");
    }

    /**
     * Checks if the server version is 1.18.
     *
     * @return True if the server version is 1.18, otherwise false.
     * @deprecated Legacy Minecraft 1.18 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_18() {
        return version.matches("(?i)v1_18_R1|v1_18_R2");
    }

    /**
     * Checks if the server version is 1.19.
     *
     * @return True if the server version is 1.19, otherwise false.
     * @deprecated Legacy Minecraft 1.19 support; removal in GravesX 2027.4.9.1.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_19() {
        return version.matches("(?i)v1_19_R1|v1_19_R2|v1_19_R3");
    }

    /**
     * Checks if the server version is 1.20.
     *
     * @return True if the server version is 1.20, otherwise false.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean is_v1_20() {
        return version.matches("(?i)v1_20_R1|v1_20_R2|v1_20_R3");
    }

    /**
     * Checks if the server version is 1.20.5/6.
     *
     * @return True if the server version is 1.20.5/6, otherwise false.
     */
    public boolean is_v1_20_5() {
        return version.matches("(?i)v1_20_R4");
    }

    /**
     * Checks if the server version is 1.21/1.21.1.
     *
     * @return True if the server version is 1.21/1.21.1, otherwise false.
     */
    public boolean is_v1_21() {
        return version.matches("(?i)v1_21_R1|(?i)v1_21_R2|(?i)v1_21_R3|(?i)v1_21_R4");
    }

    /**
     * Indicates whether the server version is at or after Minecraft 1.20.5.
     *
     * <p>This flag is typically precomputed during version detection and can be used to gate
     * features or API calls introduced in 1.20.5+.</p>
     *
     * @return {@code true} if the server is running Minecraft 1.20.5 or newer; {@code false} otherwise
     */
    public boolean isPost1_20_5() {
        return isPost1_20_5;
    }

    /**
     * Indicates whether the server version is at or after API v1_21_R5.
     *
     * @return True if the server version is API v1_21_R5 or newer. False otherwise.
     */
    public boolean is_v1_21_R5() {
        return version.matches("(?i)v1_21_R5");
    }

    /**
     * Indicates whether the server version is at or after Minecraft 1.21.9.
     *
     * @return {@code true} if the server is running Minecraft 1.21.9 or newer; {@code false} otherwise
     */
    public boolean isPost1_21_9() {
        return isPost1_21_9;
    }

    /**
     * Indicates whether the server supports {@code TextDisplay} entities.
     *
     * @return {@code true} if {@code TextDisplay} is available on this server; {@code false} otherwise
     */
    public boolean isHasTextDisplays() {
        return hasTextDisplays;
    }

    /**
     * Material names that changed after the 1.13 flattening. Each group is one item under every name it has
     * had, oldest first, so the last entry is the newest; add a future rename to the end of its group.
     * Verified against the API jars from 1.13 to 26.4.
     */
    private static final String[][] MATERIAL_RENAMES = {
            {"SIGN", "OAK_SIGN"},                                       // 1.14
            {"WALL_SIGN", "OAK_WALL_SIGN"},                             // 1.14
            {"CACTUS_GREEN", "GREEN_DYE"},                              // 1.14
            {"ROSE_RED", "RED_DYE"},                                    // 1.14
            {"DANDELION_YELLOW", "YELLOW_DYE"},                         // 1.14
            {"ZOMBIE_PIGMAN_SPAWN_EGG", "ZOMBIFIED_PIGLIN_SPAWN_EGG"},  // 1.16
            {"GRASS_PATH", "DIRT_PATH"},                                // 1.17
            {"GRASS", "SHORT_GRASS"},                                   // 1.20.3
            {"SCUTE", "TURTLE_SCUTE"},                                  // 1.20.5
            {"CHAIN", "IRON_CHAIN"},                                    // 1.21.9
    };

    /**
     * Materials that do not exist on older versions, as {@code {material, fallback}}. One way only.
     */
    private static final String[][] MATERIAL_FALLBACKS = {
            {"RECOVERY_COMPASS", "COMPASS"},                            // added 1.19
    };

    /**
     * Pre-1.13 (1.8–1.12) names, as {@code {modern, legacy}}. Before 1.13 a modern name falls back to its
     * legacy name; from 1.13 a legacy name falls back to its modern name. Verified against Bukkit's legacy
     * material list.
     */
    private static final String[][] LEGACY_MATERIALS = {
            {"PLAYER_HEAD", "SKULL_ITEM"}, {"PLAYER_WALL_HEAD", "SKULL"}, {"RECOVERY_COMPASS", "COMPASS"},
            {"OAK_SIGN", "SIGN"}, {"OAK_WALL_SIGN", "WALL_SIGN"}, {"GRASS_BLOCK", "GRASS"},
            {"SHORT_GRASS", "LONG_GRASS"}, {"DIRT_PATH", "GRASS_PATH"}, {"OAK_PLANKS", "WOOD"},
            {"OAK_LOG", "LOG"}, {"OAK_LEAVES", "LEAVES"}, {"OAK_SAPLING", "SAPLING"}, {"OAK_SLAB", "STEP"},
            {"OAK_STAIRS", "WOOD_STAIRS"}, {"OAK_FENCE", "FENCE"}, {"OAK_FENCE_GATE", "FENCE_GATE"},
            {"OAK_DOOR", "WOOD_DOOR"}, {"OAK_TRAPDOOR", "TRAP_DOOR"}, {"OAK_PRESSURE_PLATE", "WOOD_PLATE"},
            {"OAK_BUTTON", "WOOD_BUTTON"}, {"OAK_BOAT", "BOAT"}, {"COBWEB", "WEB"},
            {"CRAFTING_TABLE", "WORKBENCH"}, {"WALL_TORCH", "TORCH"}, {"IRON_BARS", "IRON_FENCE"},
            {"SPAWNER", "MOB_SPAWNER"}, {"NETHER_PORTAL", "PORTAL"}, {"END_PORTAL", "ENDER_PORTAL"},
            {"END_PORTAL_FRAME", "ENDER_PORTAL_FRAME"}, {"END_STONE", "ENDER_STONE"},
            {"TERRACOTTA", "HARD_CLAY"}, {"WHITE_WOOL", "WOOL"}, {"WHITE_BED", "BED"}, {"LILY_PAD", "WATER_LILY"},
            {"CLOCK", "WATCH"}, {"GUNPOWDER", "SULPHUR"}, {"EXPERIENCE_BOTTLE", "EXP_BOTTLE"},
            {"FIREWORK_ROCKET", "FIREWORK"}, {"FIRE_CHARGE", "FIREBALL"},
            {"ENCHANTING_TABLE", "ENCHANTMENT_TABLE"}, {"ENCHANTED_GOLDEN_APPLE", "GOLDEN_APPLE"},
            {"COOKED_PORKCHOP", "GRILLED_PORK"}, {"PORKCHOP", "PORK"}, {"COOKED_COD", "COOKED_FISH"},
            {"COD", "RAW_FISH"}, {"WHEAT_SEEDS", "SEEDS"}, {"MELON_SLICE", "MELON"}, {"MELON", "MELON_BLOCK"},
            {"MUSHROOM_STEW", "MUSHROOM_SOUP"}, {"WRITABLE_BOOK", "BOOK_AND_QUILL"}, {"REPEATER", "DIODE"},
            {"COMPARATOR", "REDSTONE_COMPARATOR"}, {"REDSTONE_TORCH", "REDSTONE_TORCH_ON"},
            {"NETHER_BRICKS", "NETHER_BRICK"}, {"NETHER_BRICK", "NETHER_BRICK_ITEM"},
            {"STONE_BRICKS", "SMOOTH_BRICK"}, {"SNOWBALL", "SNOW_BALL"}, {"CARROT", "CARROT_ITEM"},
            {"POTATO", "POTATO_ITEM"}, {"GLISTERING_MELON_SLICE", "SPECKLED_MELON"}, {"ENDER_EYE", "EYE_OF_ENDER"},
            {"FILLED_MAP", "MAP"}, {"LEAD", "LEASH"}, {"TOTEM_OF_UNDYING", "TOTEM"}, {"POPPY", "RED_ROSE"},
            {"DANDELION", "YELLOW_FLOWER"}, {"PISTON", "PISTON_BASE"}, {"STICKY_PISTON", "PISTON_STICKY_BASE"},
            {"RAIL", "RAILS"}, {"COMMAND_BLOCK", "COMMAND"}, {"CARVED_PUMPKIN", "PUMPKIN"},
            {"NETHER_QUARTZ_ORE", "QUARTZ_ORE"}, {"MYCELIUM", "MYCEL"}, {"BRICKS", "BRICK"}, {"BRICK", "CLAY_BRICK"},
            {"COBBLESTONE_WALL", "COBBLE_WALL"}, {"GOLDEN_SWORD", "GOLD_SWORD"}, {"GOLDEN_PICKAXE", "GOLD_PICKAXE"},
            {"GOLDEN_AXE", "GOLD_AXE"}, {"GOLDEN_SHOVEL", "GOLD_SPADE"}, {"GOLDEN_HOE", "GOLD_HOE"},
            {"GOLDEN_HELMET", "GOLD_HELMET"}, {"GOLDEN_CHESTPLATE", "GOLD_CHESTPLATE"},
            {"GOLDEN_LEGGINGS", "GOLD_LEGGINGS"}, {"GOLDEN_BOOTS", "GOLD_BOOTS"},
            {"GOLDEN_HORSE_ARMOR", "GOLD_BARDING"}, {"IRON_HORSE_ARMOR", "IRON_BARDING"},
            {"DIAMOND_HORSE_ARMOR", "DIAMOND_BARDING"}, {"WOODEN_SWORD", "WOOD_SWORD"},
            {"WOODEN_PICKAXE", "WOOD_PICKAXE"}, {"WOODEN_AXE", "WOOD_AXE"}, {"WOODEN_SHOVEL", "WOOD_SPADE"},
            {"WOODEN_HOE", "WOOD_HOE"}, {"STONE_SHOVEL", "STONE_SPADE"}, {"IRON_SHOVEL", "IRON_SPADE"},
            {"DIAMOND_SHOVEL", "DIAMOND_SPADE"},
    };

    /**
     * Particle names, oldest first (old vanilla command names, then Bukkit names, then the 1.20.5+ vanilla
     * names), so the last entry is the newest; add a future rename to the end of its group.
     * Verified against the API jars from 1.13 to 26.4.
     */
    private static final String[][] PARTICLE_RENAMES = {
            {"REDDUST", "REDSTONE", "DUST"},
            {"ENCHANTMENTTABLE", "ENCHANTMENT_TABLE", "ENCHANT"},
            {"EXPLODE", "EXPLOSION_NORMAL", "POOF"},
            {"LARGEEXPLODE", "LARGE_EXPLOSION", "EXPLOSION_LARGE", "EXPLOSION"},
            {"HUGEEXPLOSION", "HUGE_EXPLOSION", "EXPLOSION_HUGE", "EXPLOSION_EMITTER"},
            {"SMOKE_NORMAL", "SMOKE"},
            {"LARGESMOKE", "SMOKE_LARGE", "LARGE_SMOKE"},
            {"WATER_BUBBLE", "BUBBLE"},
            {"WATER_SPLASH", "SPLASH"},
            {"WATER_WAKE", "FISHING"},
            {"DROPLET", "WATER_DROP", "RAIN"},
            {"DRIPWATER", "DRIP_WATER", "DRIPPING_WATER"},
            {"DRIPLAVA", "DRIP_LAVA", "DRIPPING_LAVA"},
            {"DEPTHSUSPEND", "SUSPENDED_DEPTH", "SUSPENDED", "UNDERWATER"},
            {"TOWNAURA", "TOWN_AURA", "MYCELIUM"},
            {"ANGRYVILLAGER", "VILLAGER_ANGRY", "ANGRY_VILLAGER"},
            {"HAPPYVILLAGER", "VILLAGER_HAPPY", "HAPPY_VILLAGER"},
            {"SPELL", "EFFECT"},
            {"SPELL_INSTANT", "INSTANT_EFFECT"},
            {"SPELL_MOB_AMBIENT", "SPELL_MOB", "ENTITY_EFFECT"},
            {"WITCHMAGIC", "SPELL_WITCH", "WITCH"},
            {"MAGICCRIT", "CRIT_MAGIC", "ENCHANTED_HIT"},
            {"ICONCRACK", "ITEM_CRACK", "ITEM"},
            {"BLOCK_DUST", "BLOCK_CRACK", "BLOCK"},
            {"SNOW_SHOVEL", "SNOWBALL", "ITEM_SNOWBALL"},               // ITEM_SNOWBALL removed in 26.4
            {"SLIME", "ITEM_SLIME"},
            {"FIREWORKS_SPARK", "FIREWORK"},
            {"MOB_APPEARANCE", "ELDER_GUARDIAN"},
            {"TOTEM", "TOTEM_OF_UNDYING"},
            {"BARRIER", "LIGHT", "BLOCK_MARKER"},                       // merged in 1.18
    };

    /**
     * Enchantment names, as {@code {Bukkit name before 1.20.5, vanilla name since}}.
     */
    private static final String[][] ENCHANTMENT_RENAMES = {
            {"DURABILITY", "UNBREAKING"}, {"PROTECTION_ENVIRONMENTAL", "PROTECTION"},
            {"PROTECTION_FIRE", "FIRE_PROTECTION"}, {"PROTECTION_FALL", "FEATHER_FALLING"},
            {"PROTECTION_EXPLOSIONS", "BLAST_PROTECTION"}, {"PROTECTION_PROJECTILE", "PROJECTILE_PROTECTION"},
            {"OXYGEN", "RESPIRATION"}, {"WATER_WORKER", "AQUA_AFFINITY"}, {"DAMAGE_ALL", "SHARPNESS"},
            {"DAMAGE_UNDEAD", "SMITE"}, {"DAMAGE_ARTHROPODS", "BANE_OF_ARTHROPODS"}, {"DIG_SPEED", "EFFICIENCY"},
            {"LOOT_BONUS_BLOCKS", "FORTUNE"}, {"LOOT_BONUS_MOBS", "LOOTING"}, {"ARROW_DAMAGE", "POWER"},
            {"ARROW_KNOCKBACK", "PUNCH"}, {"ARROW_FIRE", "FLAME"}, {"ARROW_INFINITE", "INFINITY"},
            {"LUCK", "LUCK_OF_THE_SEA"},
    };

    /**
     * Potion effect names, as {@code {Bukkit name before 1.20.5, vanilla name since}}.
     */
    private static final String[][] POTION_EFFECT_RENAMES = {
            {"DAMAGE_RESISTANCE", "RESISTANCE"}, {"SLOW", "SLOWNESS"}, {"FAST_DIGGING", "HASTE"},
            {"SLOW_DIGGING", "MINING_FATIGUE"}, {"INCREASE_DAMAGE", "STRENGTH"}, {"HEAL", "INSTANT_HEALTH"},
            {"HARM", "INSTANT_DAMAGE"}, {"JUMP", "JUMP_BOOST"}, {"CONFUSION", "NAUSEA"},
    };

    private static final Map<String, String[]> MATERIAL_RENAME_MAP = groupMap(MATERIAL_RENAMES);
    private static final Map<String, String[]> PARTICLE_RENAME_MAP = groupMap(PARTICLE_RENAMES);
    private static final Map<String, String[]> ENCHANTMENT_RENAME_MAP = groupMap(ENCHANTMENT_RENAMES);
    private static final Map<String, String[]> POTION_EFFECT_RENAME_MAP = groupMap(POTION_EFFECT_RENAMES);

    /**
     * Material fallbacks for the running server, built on first use: one-way fallbacks plus legacy names in
     * the useful direction (modern to legacy before 1.13, legacy to modern from 1.13).
     */
    private volatile Map<String, List<String>> materialFallbacks;

    /**
     * Checks whether the server has no versioned CraftBukkit package (e.g. Paper 1.20.5+ and 26.x). Such a
     * server is presumed to be the newest version, so name lookups try the newest name first.
     */
    private boolean isUnversioned() {
        return !version.matches("(?i)v\\d+_\\d+_R\\d+");
    }

    /**
     * Retrieves the particle for the given name on the running version. Accepts current names, names from
     * older versions (e.g. {@code REDSTONE} on 1.20.5+, {@code DUST} on 1.20.4) and old vanilla command
     * names (e.g. {@code reddust}), in any case. On an unversioned server the newest name is preferred.
     *
     * @param particle The particle name.
     * @return The Particle corresponding to the given particle name.
     * @throws GravesXIllegalArgumentException if no particle by that name or any alias exists on this version.
     */
    public Particle getParticleForVersion(String particle) {
        Particle result = resolve(particle, PARTICLE_RENAME_MAP, Collections.emptyMap(), VersionManager::lookupParticle);
        if (result == null) {
            throw new GravesXIllegalArgumentException("Particle " + particle + " does not exist on " + version + ".");
        }
        return result;
    }

    /**
     * Retrieves the enchantment for the given name on the running version. Accepts both the Bukkit names used
     * before 1.20.5 (e.g. {@code DURABILITY}) and the vanilla names used since (e.g. {@code UNBREAKING}).
     *
     * @param enchantment The enchantment name.
     * @return The Enchantment corresponding to the given enchantment name.
     * @throws IllegalArgumentException if no enchantment by that name or any alias exists on this version.
     */
    public Enchantment getEnchantmentForVersion(String enchantment) {
        Enchantment result = resolve(enchantment, ENCHANTMENT_RENAME_MAP, Collections.emptyMap(), this::lookupEnchantment);
        if (result == null) {
            throw new IllegalArgumentException("Enchantment " + enchantment + " does not exist on " + version + ".");
        }
        return result;
    }

    /**
     * Retrieves the material for the given name on the running version. Accepts current names, names renamed
     * since 1.13 (e.g. {@code CHAIN} on 1.21.9+), modern names on 1.8–1.12 (e.g. {@code PLAYER_HEAD}) and
     * legacy names on 1.13+ (e.g. {@code SKULL_ITEM}). Items that do not exist yet fall back to their closest
     * equivalent, e.g. {@code RECOVERY_COMPASS} to {@code COMPASS} before 1.19. On an unversioned server a
     * renamed item resolves to its newest name.
     *
     * @param material The material name.
     * @return The Material corresponding to the given material name.
     * @throws IllegalArgumentException if no material by that name or any alias exists on this version.
     */
    public Material getMaterialForVersion(String material) {
        boolean flattened = hasBlockData();
        if (materialFallbacks == null) {
            Map<String, List<String>> fallbacks = new HashMap<>();
            for (String[] pair : MATERIAL_FALLBACKS) addFallback(fallbacks, pair[0], pair[1]);
            for (String[] pair : LEGACY_MATERIALS) {
                if (flattened) addFallback(fallbacks, pair[1], pair[0]);
                else addFallback(fallbacks, pair[0], pair[1]);
            }
            materialFallbacks = fallbacks;
        }

        // Post-1.13 renames mean nothing before the flattening (GRASS was the grass block there).
        Map<String, String[]> renames = flattened ? MATERIAL_RENAME_MAP : Collections.emptyMap();
        Material result = resolve(material, renames, materialFallbacks, VersionManager::lookupMaterial);
        if (result == null && flattened) {
            result = fromLegacyMaterial(normalize(material));
        }
        if (result == null) {
            throw new IllegalArgumentException("Material " + material + " does not exist on " + version + ".");
        }
        return result;
    }

    /**
     * Retrieves the potion effect type for the given name on the running version. Accepts both the Bukkit names
     * used before 1.20.5 (e.g. {@code DAMAGE_RESISTANCE}) and the vanilla names used since (e.g. {@code RESISTANCE}).
     *
     * @param potionEffect The potion effect name.
     * @return The PotionEffectType corresponding to the given name.
     * @throws IllegalArgumentException if no potion effect by that name or any alias exists on this version.
     */
    public PotionEffectType getPotionEffectTypeFromVersion(String potionEffect) {
        PotionEffectType result = resolve(potionEffect, POTION_EFFECT_RENAME_MAP, Collections.emptyMap(), this::lookupPotionEffectType);
        if (result == null) {
            throw new IllegalArgumentException("Potion Effect Type " + potionEffect + " does not exist on " + version + ".");
        }
        return result;
    }

    /**
     * Resolves a name to the first candidate the lookup finds. Candidates, in order: on an unversioned server
     * the newest name of its rename group; the name as given; the rest of its rename group, newest first; then
     * its one-way fallbacks.
     */
    private <T> T resolve(String name, Map<String, String[]> renames, Map<String, List<String>> fallbacks,
                          Function<String, T> lookup) {
        if (name == null || name.isBlank()) return null;
        String normalized = normalize(name);

        Set<String> candidates = new LinkedHashSet<>();
        String[] group = renames.get(normalized);
        if (group != null && isUnversioned()) candidates.add(group[group.length - 1]);
        candidates.add(normalized);
        if (group != null) {
            for (int i = group.length - 1; i >= 0; i--) candidates.add(group[i]);
        }
        for (String candidate : new ArrayList<>(candidates)) {
            candidates.addAll(fallbacks.getOrDefault(candidate, Collections.emptyList()));
        }

        for (String candidate : candidates) {
            T result = lookup.apply(candidate);
            if (result != null) return result;
        }
        return null;
    }

    /**
     * Upper-cases a name and strips a {@code minecraft:} prefix, so {@code minecraft:iron_chain} becomes
     * {@code IRON_CHAIN}.
     */
    private static String normalize(String name) {
        String normalized = name.trim();
        int colon = normalized.indexOf(':');
        if (colon >= 0) normalized = normalized.substring(colon + 1);
        return normalized.toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
    }

    private static Map<String, String[]> groupMap(String[][] groups) {
        Map<String, String[]> map = new HashMap<>();
        for (String[] group : groups) {
            for (String name : group) map.putIfAbsent(name, group);
        }
        return Collections.unmodifiableMap(map);
    }

    private static void addFallback(Map<String, List<String>> map, String name, String fallback) {
        List<String> list = map.computeIfAbsent(name, k -> new ArrayList<>());
        if (!list.contains(fallback)) list.add(fallback);
    }

    private static Particle lookupParticle(String name) {
        try {
            return CompatibilityParticleEnum.valueOf(name);
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    private static Material lookupMaterial(String name) {
        try {
            Material material = Material.getMaterial(name);
            return material != null && !material.name().startsWith("LEGACY_") ? material : null;
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    /**
     * Converts a pre-1.13 name to its modern material using the server's own legacy table. Last resort only:
     * Paper logs a warning the first time legacy material support loads.
     */
    private static Material fromLegacyMaterial(String name) {
        try {
            Method match = Material.class.getMethod("matchMaterial", String.class, boolean.class);
            Material legacy = (Material) match.invoke(null, name, true);
            if (legacy == null || !legacy.name().startsWith("LEGACY_")) return null;

            Object unsafe = Bukkit.class.getMethod("getUnsafe").invoke(null);
            Material modern = (Material) unsafe.getClass().getMethod("fromLegacy", Material.class).invoke(unsafe, legacy);
            return modern != null && !modern.name().startsWith("LEGACY_") && modern != Material.AIR ? modern : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Enchantment lookupEnchantment(String name) {
        if (hasBlockData()) {
            Enchantment byKey = enchantmentByKey(name);
            if (byKey != null) return byKey;
        }
        try {
            return Enchantment.getByName(name);
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    private static Enchantment enchantmentByKey(String name) {
        try {
            return Enchantment.getByKey(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT)));
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    private PotionEffectType lookupPotionEffectType(String name) {
        if (hasBlockData()) {
            PotionEffectType byKey = potionEffectTypeByKey(name);
            if (byKey != null) return byKey;
        }
        try {
            return PotionEffectType.getByName(name);
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    private static PotionEffectType potionEffectTypeByKey(String name) {
        try {
            return PotionEffectType.getByKey(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT)));
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }
}
