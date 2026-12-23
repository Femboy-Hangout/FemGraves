package com.ranull.graves.manager;

import dev.cwhead.GravesX.compatibility.CompatibilityParticleEnum;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.potion.PotionEffectType;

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
                    && !is_v1_13() && !is_v1_14() && !is_v1_15() && !is_v1_16() && !is_v1_17() && !is_v1_18();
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
        return hasClass("io.papermc.paper.configuration.ServerConfiguration")
                || hasClass("io.papermc.paper.ServerBuildInfo")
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
     * Retrieves the appropriate particle type for the given version.
     *
     * @param particle The particle name.
     * @return The Particle enum corresponding to the given particle name.
     */
    public Particle getParticleForVersion(String particle) {
        return switch (particle) {
            case "REDSTONE", "REDDUST" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("REDSTONE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("DUST");
                }
            }
            case "DUST" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("DUST");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("REDSTONE");
                }
            }
            case "ENCHANTMENT_TABLE", "ENCHANTMENTTABLE" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("ENCHANTMENT_TABLE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("ENCHANT");
                }
            }
            case "ENCHANT" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("ENCHANT");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("ENCHANTMENT_TABLE");
                }
            }
            case "EXPLOSION_NORMAL", "EXPLODE" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION_NORMAL");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("POOF");
                }
            }
            case "POOF" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("POOF");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION_NORMAL");
                }
            }
            case "EXPLOSION_LARGE", "LARGE_EXPLOSION" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION_LARGE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION");
                }
            }
            case "EXPLOSION" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION_LARGE");
                }
            }
            case "EXPLOSION_HUGE", "HUGE_EXPLOSION" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION_HUGE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION_EMITTER");
                }
            }
            case "EXPLOSION_EMITTER" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION_EMITTER");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("EXPLOSION_HUGE");
                }
            }
            case "SMOKE_NORMAL" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SMOKE_NORMAL");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SMOKE");
                }
            }
            case "SMOKE" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SMOKE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SMOKE_NORMAL");
                }
            }
            case "SMOKE_LARGE", "LARGESMOKE" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SMOKE_LARGE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("LARGE_SMOKE");
                }
            }
            case "LARGE_SMOKE" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("LARGE_SMOKE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SMOKE_LARGE");
                }
            }
            case "WATER_BUBBLE" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("WATER_BUBBLE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("BUBBLE");
                }
            }
            case "BUBBLE" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("BUBBLE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("WATER_BUBBLE");
                }
            }
            case "WATER_SPLASH", "SPLASH" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("WATER_SPLASH");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SPLASH");
                }
            }
            case "WATER_WAKE" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("WATER_WAKE");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("FISHING");
                }
            }
            case "FISHING" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("FISHING");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("WATER_WAKE");
                }
            }
            case "WATER_DROP", "DROPLET" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("WATER_DROP");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("RAIN");
                }
            }
            case "RAIN" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("RAIN");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("WATER_DROP");
                }
            }
            case "DRIP_WATER", "DRIPWATER" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("DRIP_WATER");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("DRIPPING_WATER");
                }
            }
            case "DRIPPING_WATER" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("DRIPPING_WATER");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("DRIP_WATER");
                }
            }
            case "DRIP_LAVA", "DRIPLAVA" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("DRIP_LAVA");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("DRIPPING_LAVA");
                }
            }
            case "DRIPPING_LAVA" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("DRIPPING_LAVA");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("DRIP_LAVA");
                }
            }
            case "SUSPENDED" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SUSPENDED");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("UNDERWATER");
                }
            }
            case "UNDERWATER" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("UNDERWATER");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SUSPENDED");
                }
            }
            case "SUSPENDED_DEPTH", "DEPTHSUSPEND" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SUSPENDED_DEPTH");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("UNDERWATER");
                }
            }
            case "TOWN_AURA", "TOWNAURA" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("TOWN_AURA");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("MYCELIUM");
                }
            }
            case "MYCELIUM" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("MYCELIUM");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("TOWN_AURA");
                }
            }
            case "VILLAGER_ANGRY", "ANGRYVILLAGER" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("VILLAGER_ANGRY");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("ANGRY_VILLAGER");
                }
            }
            case "ANGRY_VILLAGER" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("ANGRY_VILLAGER");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("VILLAGER_ANGRY");
                }
            }
            case "VILLAGER_HAPPY", "HAPPYVILLAGER" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("VILLAGER_HAPPY");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("HAPPY_VILLAGER");
                }
            }
            case "HAPPY_VILLAGER" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("HAPPY_VILLAGER");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("VILLAGER_HAPPY");
                }
            }
            case "SPELL" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SPELL");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("EFFECT");
                }
            }
            case "EFFECT" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("EFFECT");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SPELL");
                }
            }
            case "SPELL_INSTANT" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SPELL_INSTANT");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("INSTANT_EFFECT");
                }
            }
            case "INSTANT_EFFECT" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("INSTANT_EFFECT");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SPELL_INSTANT");
                }
            }
            case "SPELL_MOB", "SPELL_MOB_AMBIENT" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SPELL_MOB");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("ENTITY_EFFECT");
                }
            }
            case "ENTITY_EFFECT" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("ENTITY_EFFECT");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SPELL_MOB");
                }
            }
            case "SPELL_WITCH", "WITCHMAGIC" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SPELL_WITCH");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("WITCH");
                }
            }
            case "WITCH" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("WITCH");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SPELL_WITCH");
                }
            }
            case "CRIT_MAGIC", "MAGICCRIT" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("CRIT_MAGIC");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("ENCHANTED_HIT");
                }
            }
            case "ENCHANTED_HIT" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("ENCHANTED_HIT");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("CRIT_MAGIC");
                }
            }
            case "ICONCRACK", "ITEM_CRACK" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("ITEM_CRACK");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("ITEM");
                }
            }
            case "ITEM" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("ITEM");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("ITEM_CRACK");
                }
            }
            case "BLOCK_CRACK", "BLOCK_DUST" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("BLOCK_CRACK");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("BLOCK");
                }
            }
            case "BLOCK" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("BLOCK");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("BLOCK_CRACK");
                }
            }
            case "SNOWBALL" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SNOWBALL");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("ITEM_SNOWBALL");
                }
            }
            case "ITEM_SNOWBALL" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("ITEM_SNOWBALL");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SNOWBALL");
                }
            }
            case "SLIME" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("SLIME");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("ITEM_SLIME");
                }
            }
            case "ITEM_SLIME" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("ITEM_SLIME");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("SLIME");
                }
            }
            case "FIREWORKS_SPARK" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("FIREWORKS_SPARK");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("FIREWORK");
                }
            }
            case "FIREWORK" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("FIREWORK");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("FIREWORKS_SPARK");
                }
            }
            case "PORTAL", "NOTE", "FLAME", "HEART", "DRAGON_BREATH", "CLOUD", "CRIT", "LAVA",
                 "ASH", "ELECTRIC_SPARK" -> CompatibilityParticleEnum.valueOf(particle);
            case "BARRIER", "LIGHT" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf(particle);
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("BLOCK_MARKER");
                }
            }
            case "BLOCK_MARKER" -> {
                try {
                    yield CompatibilityParticleEnum.valueOf("BLOCK_MARKER");
                } catch (Exception e) {
                    yield CompatibilityParticleEnum.valueOf("BARRIER");
                }
            }
            default -> CompatibilityParticleEnum.valueOf(particle);
        };
    }

    /**
     * Retrieves the appropriate enchantment type for the given version.
     *
     * @param enchantment The enchantment name.
     * @return The Enchantment enum corresponding to the given enchantment name.
     */
    public Enchantment getEnchantmentForVersion(String enchantment) {
        Enchantment toReturn = switch (enchantment) {
            case "DURABILITY" -> {
                try {
                    Enchantment e = Enchantment.getByName("DURABILITY");
                    if (e == null) e = Enchantment.getByName("UNBREAKING"); // 1.20.5+
                    yield e;
                } catch (NullPointerException | IllegalArgumentException ex) {
                    yield Enchantment.getByName("UNBREAKING"); // 1.20.5+
                }
            }
            // Add other cases for different enchantments here
            default -> null;
        };

        if (toReturn == null) {
            throw new IllegalArgumentException("Enchantment can't be null. This is a bug.");
        }

        return toReturn;
    }

    /**
     * Retrieves the appropriate enchantment type for the given version.
     *
     * @param material The enchantment name.
     * @return The Material enum corresponding to the given material name.
     */
    public Material getMaterialForVersion(String material) {
        Material toReturn = switch (material) {
            case "RECOVERY_COMPASS" -> {
                try {
                    yield Material.valueOf("RECOVERY_COMPASS"); // 1.19+
                } catch (NullPointerException | IllegalArgumentException e) {
                    yield Material.valueOf("COMPASS"); // older than 1.19
                }
            }
            // Add other cases for different materials here
            default -> null;
        };

        if (toReturn == null) {
            throw new IllegalArgumentException("Material can't be null. This is a bug.");
        }

        return toReturn;
    }

    public PotionEffectType getPotionEffectTypeFromVersion(String potionEffect) {
        PotionEffectType toReturn = switch (potionEffect) {
            case "RESISTANCE" -> {
                try {
                    yield PotionEffectType.getByName("RESISTANCE");
                } catch (NullPointerException | IllegalArgumentException e) {
                    yield PotionEffectType.getByName("DAMAGE_RESISTANCE");
                }
            }
            case "FIRE_RESISTANCE" -> PotionEffectType.getByName("FIRE_RESISTANCE");
            // Add other cases for different sounds here
            default -> null;
        };

        if (toReturn == null) {
            throw new IllegalArgumentException("Potion Effect Type can't be null. This is a bug.");
        }

        return toReturn;
    }
}