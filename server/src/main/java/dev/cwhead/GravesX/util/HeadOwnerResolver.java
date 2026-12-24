package dev.cwhead.GravesX.util;

import com.ranull.graves.Graves;
import com.ranull.graves.util.MaterialUtil;
import com.ranull.skulltextureapi.SkullTextureAPI;
import dev.cwhead.GravesX.integration.Floodgate;
import me.jay.GravesX.util.SkinTextureUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.Plugin;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Gives a skull block an owner from a name, resolving names that are not valid Java profile names
 * instead of skipping them.
 */
public final class HeadOwnerResolver {

    private HeadOwnerResolver() {}

    /**
     * Applies an owner to a skull by name
     *
     * @param plugin          the plugin
     * @param skull           the skull block state
     * @param name            the owner name (nullable)
     * @param mobType         the owner's entity type when known, or null
     * @param fallbackTexture a Base64 texture to use if nothing else resolves, or null
     * @param onBedrockSkin   called with a fetched Bedrock skin (e.g. to save it on the grave), or null
     */
    public static void applyOwnerByName(Graves plugin, Skull skull, String name, EntityType mobType, String fallbackTexture, Consumer<Floodgate.BedrockSkin> onBedrockSkin) {
        if (name == null || name.isEmpty()) return;

        if (SkinTextureUtil.isValidProfileName(name)) {
            applyJavaName(skull, name);
            return;
        }

        Floodgate floodgate = plugin.getIntegrationManager().hasFloodgate() ? plugin.getIntegrationManager().getFloodgate() : null;
        if (floodgate != null && floodgate.isBedrockName(name)) {
            if (fallbackTexture != null && !fallbackTexture.isEmpty()) {
                setTexture(plugin, skull, name, fallbackTexture);
            }
            applyBedrockName(plugin, floodgate, skull.getLocation(), name, onBedrockSkin);
            return;
        }

        String texture = getMobTexture(mobType != null ? mobType : parseEntityType(name));
        if (texture == null || texture.isEmpty()) texture = fallbackTexture;
        if (texture != null && !texture.isEmpty()) {
            setTexture(plugin, skull, name, texture);
        }
    }

    @SuppressWarnings("deprecation")
    private static void applyJavaName(Skull skull, String name) {
        try {
            skull.setOwningPlayer(Bukkit.getOfflinePlayer(name));
        } catch (Throwable throwable) {
            try {
                skull.setOwner(name);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void applyBedrockName(Graves plugin, Floodgate floodgate, Location location, String name,
                                         Consumer<Floodgate.BedrockSkin> onBedrockSkin) {
        floodgate.fetchSkinByName(name).thenAccept(skin -> {
            if (skin == null) return;

            plugin.getSchedulerManager().runTask(location, () -> {
                if (onBedrockSkin != null) onBedrockSkin.accept(skin);

                Block block = location.getBlock();
                if (!MaterialUtil.isPlayerHead(block.getType()) || !(block.getState() instanceof Skull current)) return;

                setTexture(plugin, current, name, skin.value());
                current.update();
            });
        });
    }

    private static void setTexture(Graves plugin, Skull skull, String name, String base64) {
        if (plugin.getVersionManager().isPost1_21_9()) {
            SkinTextureUtil_post_1_21_9.setSkullBlockTexture(skull, name, base64);
        } else {
            SkinTextureUtil.setSkullBlockTexture(skull, name, base64);
        }
    }

    /**
     * Turns a mob name such as {@code Zombie Villager} or {@code zombie-villager} into its entity type.
     */
    private static EntityType parseEntityType(String name) {
        String normalized = name.trim().toUpperCase(Locale.ROOT).replaceAll("[\\s-]+", "_");
        try {
            return EntityType.valueOf(normalized);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String getMobTexture(EntityType entityType) {
        if (entityType == null || entityType == EntityType.PLAYER) return null;

        Plugin skullTextureAPI = Bukkit.getPluginManager().getPlugin("SkullTextureAPI");
        if (!(skullTextureAPI instanceof SkullTextureAPI) || !skullTextureAPI.isEnabled()) return null;

        try {
            return SkullTextureAPI.getTexture(entityType);
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }
}
