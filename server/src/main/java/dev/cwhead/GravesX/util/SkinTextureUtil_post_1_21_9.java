package dev.cwhead.GravesX.util;

import com.ranull.graves.util.Base64Util;
import com.ranull.skulltextureapi.SkullTextureAPI;
import me.jay.GravesX.util.SkinTextureUtil;
import org.bukkit.Bukkit;
import org.bukkit.block.Skull;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.util.UUID;

/**
 * Utility class for handling player skins and textures.
 */
public class SkinTextureUtil_post_1_21_9 {

    private SkinTextureUtil_post_1_21_9() {}

    /**
     * Sanitizes a player profile name so {@link Bukkit#createPlayerProfile(UUID, String)} never throws
     * on Paper 26.3/26.4.1 (for example with long Floodgate/Bedrock or mob names exceeding 16 characters).
     *
     * @param name raw profile name (nullable)
     * @return a profile name of at most 16 valid characters, or {@code null} when empty
     */
    public static String sanitizeProfileName(String name) {
        if (name == null) return null;
        String cleaned = name.replaceAll("[^A-Za-z0-9_]", "");
        if (cleaned.isEmpty()) return null;
        return cleaned.length() > 16 ? cleaned.substring(0, 16) : cleaned;
    }

    /** Create a PlayerProfile with a custom Base64 texture */
    private static PlayerProfile createProfileWithTexture(String name, String base64) {
        PlayerProfile profile = Bukkit.createPlayerProfile(UUID.randomUUID(), SkinTextureUtil.sanitizeProfileName(name));
        java.net.URL skinUrl = Base64Util.extractSkinURL(base64);
        if (skinUrl != null) {
            PlayerTextures textures = profile.getTextures();
            textures.setSkin(skinUrl);
            profile.setTextures(textures);
        }
        return profile;
    }

    /**
     * Sets the texture of a Skull block.
     *
     * @param skull  The Skull block.
     * @param name   The name associated with the texture.
     * @param base64 The Base64 encoded texture.
     */
    public static void setSkullBlockTexture(Skull skull, String name, String base64) {
        try {
            PlayerProfile profile = createProfileWithTexture(name, base64);
            skull.setOwnerProfile(profile);
        } catch (Throwable t) {
            Bukkit.getLogger().warning("Failed to set Skull texture: " + t);
            t.printStackTrace();
        }
    }

    /**
     * Sets the texture of a Skull item stack.
     *
     * @param skullMeta The SkullMeta item meta.
     * @param name      The name associated with the texture.
     * @param base64    The Base64 encoded texture.
     */
    public static void setSkullBlockTexture(SkullMeta skullMeta, String name, String base64) {
        try {
            PlayerProfile profile = createProfileWithTexture(name, base64);
            skullMeta.setOwnerProfile(profile);
        } catch (Throwable t) {
            Bukkit.getLogger().warning("Failed to set SkullMeta texture: " + t);
            t.printStackTrace();
        }
    }

    /**
     * Retrieves the texture of an Entity.
     *
     * @param entity The entity from which to get the texture.
     * @return The Base64 encoded texture string, or null if not found.
     */
    public static String getTexture(Entity entity) {
        if (entity instanceof Player player) {
            PlayerProfile profile = player.getPlayerProfile();
            if (profile.getTextures().getSkin() != null) {
                return profile.getTextures().getSkin().toString();
            }
        } else {
            Plugin api = Bukkit.getPluginManager().getPlugin("SkullTextureAPI");
            if (api instanceof SkullTextureAPI && api.isEnabled()) {
                try {
                    String base64 = SkullTextureAPI.getTexture(entity);
                    if (base64 != null && !base64.isEmpty()) return base64;
                } catch (NoSuchMethodError ignored) {}
            }
        }
        return null;
    }

    /**
     * Retrieves the GameProfile of a Player.
     *
     * @param player The player from which to get the GameProfile.
     * @return The GameProfile of the player, or null if not found.
     */
    public static PlayerProfile getPlayerProfile(Player player) {
        return player.getPlayerProfile();
    }

    public static PlayerProfile createProfileFromTextureString(UUID uuid, String name, String textureOrBase64OrHash) {
        PlayerProfile profile = Bukkit.createPlayerProfile(uuid, SkinTextureUtil.sanitizeProfileName(name));

        try {
            if (textureOrBase64OrHash == null || textureOrBase64OrHash.isEmpty()) return profile;

            String s = textureOrBase64OrHash.trim();

            if (s.startsWith("http://") || s.startsWith("https://")) {
                PlayerTextures textures = profile.getTextures();
                textures.setSkin(new java.net.URL(s));
                profile.setTextures(textures);
                return profile;
            }

            if (s.matches("^[0-9a-fA-F]{32,}$")) {
                PlayerTextures textures = profile.getTextures();
                textures.setSkin(new java.net.URL("https://textures.minecraft.net/texture/" + s));
                profile.setTextures(textures);
                return profile;
            }

            java.net.URL url = Base64Util.extractSkinURL(s);
            if (url != null) {
                PlayerTextures textures = profile.getTextures();
                textures.setSkin(url);
                profile.setTextures(textures);
            }
        } catch (Throwable t) {
            Bukkit.getLogger().warning("Failed to build PlayerProfile from texture: " + t);
            t.printStackTrace();
        }

        return profile;
    }

}
