package me.jay.GravesX.util;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.ranull.skulltextureapi.SkullTextureAPI;
import org.bukkit.Bukkit;
import org.bukkit.block.Skull;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Utility class for handling player skins and textures.
 */
public final class SkinTextureUtil {
    private SkinTextureUtil() {}

    private static volatile String GAMEPROFILE_METHOD;

    /**
     * Name used for a profile when nothing valid is left after sanitizing.
     */
    public static final String DEFAULT_PROFILE_NAME = "GravesX";

    private static final Pattern VALID_PROFILE_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Pattern INVALID_PROFILE_NAME_CHARS = Pattern.compile("[^A-Za-z0-9_]");
    private static final Pattern COLOR_CODE = Pattern.compile("\u00A7.");

    /**
     * Checks whether a name is a valid Java profile name: 1–16 characters of {@code A-Z a-z 0-9 _}.
     * Use this before looking a player up by name; Bedrock (Floodgate) names such as {@code .Steve} and
     * mob names such as {@code Zombie Villager} are not valid.
     *
     * @param name the name (nullable)
     * @return true if the name is valid
     */
    public static boolean isValidProfileName(String name) {
        return name != null && VALID_PROFILE_NAME.matcher(name).matches();
    }

    /**
     * Turns any name into a valid profile name, so creating a profile never throws
     * {@link IllegalArgumentException}. Spaces and dashes become {@code _}, other invalid characters
     * (such as a Floodgate {@code .} or {@code *} prefix) and colour codes are dropped, and the result is cut to 16 characters.
     * Only use the result as a label: it may match a different real player, so never look a player up by it.
     *
     * @param name the name (nullable)
     * @return a valid profile name, or {@link #DEFAULT_PROFILE_NAME} if nothing valid is left
     */
    public static String sanitizeProfileName(String name) {
        if (name == null) return DEFAULT_PROFILE_NAME;
        if (isValidProfileName(name)) return name;

        String sanitized = INVALID_PROFILE_NAME_CHARS.matcher(
                COLOR_CODE.matcher(name).replaceAll("").trim().replaceAll("[\\s-]+", "_")).replaceAll("");
        if (sanitized.length() > 16) sanitized = sanitized.substring(0, 16);
        return sanitized.isEmpty() ? DEFAULT_PROFILE_NAME : sanitized;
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
            GameProfile gameProfile = new GameProfile(UUID.randomUUID(), sanitizeProfileName(name));

            try {
                gameProfile.properties().put("textures", new Property("textures", base64));
                Field profileField = skull.getClass().getDeclaredField("profile");
                profileField.setAccessible(true);
                if (profileField.getType().getSimpleName().contains("ResolvableProfile")) {
                    Constructor<?> resolvableProfileConstructor = Class.forName("net.minecraft.world.item.component.ResolvableProfile")
                            .getDeclaredConstructor(GameProfile.class);
                    resolvableProfileConstructor.setAccessible(true);
                    Object resolvableProfileInstance = resolvableProfileConstructor.newInstance(gameProfile);
                    profileField.set(skull, resolvableProfileInstance);
                } else {
                    profileField.set(skull, gameProfile);
                }
            } catch (NoSuchMethodError | IllegalAccessException | NoSuchMethodException | ClassNotFoundException |
                     InstantiationException | InvocationTargetException e) {
                gameProfile.getProperties().put("textures", new Property("textures", base64));
                Field profileField = skull.getClass().getDeclaredField("profile");
                profileField.setAccessible(true);
                if (profileField.getType().getSimpleName().contains("ResolvableProfile")) {
                    Constructor<?> resolvableProfileConstructor = Class.forName("net.minecraft.world.item.component.ResolvableProfile")
                            .getDeclaredConstructor(GameProfile.class);
                    resolvableProfileConstructor.setAccessible(true);
                    Object resolvableProfileInstance = resolvableProfileConstructor.newInstance(gameProfile);
                    profileField.set(skull, resolvableProfileInstance);
                } else {
                    profileField.set(skull, gameProfile);
                }
            }
        } catch (NoSuchMethodError | IllegalAccessException | NoSuchFieldException | InstantiationException |
                 InvocationTargetException | ClassNotFoundException | NoSuchMethodException exception) {
            try {
                dev.cwhead.GravesX.util.SkinTextureUtil_post_1_21_9.setSkullBlockTexture(skull, name, base64);
            } catch (Throwable fallbackFailure) {
                Bukkit.getLogger().warning("Failed to set the Skull texture. Cause: " +
                        (exception.getCause() != null ? exception.getCause() : exception).toString());
            }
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
            GameProfile gameProfile = new GameProfile(UUID.randomUUID(), sanitizeProfileName(name));

            try {
                gameProfile.properties().put("textures", new Property("textures", base64));
                Field profileField = skullMeta.getClass().getDeclaredField("profile");
                profileField.setAccessible(true);
                if (profileField.getType().getSimpleName().contains("ResolvableProfile")) {
                    Constructor<?> resolvableProfileConstructor = Class.forName("net.minecraft.world.item.component.ResolvableProfile")
                            .getDeclaredConstructor(GameProfile.class);
                    resolvableProfileConstructor.setAccessible(true);
                    Object resolvableProfileInstance = resolvableProfileConstructor.newInstance(gameProfile);
                    profileField.set(skullMeta, resolvableProfileInstance);
                } else {
                    profileField.set(skullMeta, gameProfile);
                }
            } catch (NoSuchMethodError | IllegalAccessException | NoSuchMethodException | ClassNotFoundException |
                     InstantiationException | java.lang.reflect.InvocationTargetException e) {
                gameProfile.getProperties().put("textures", new Property("textures", base64));
                Field profileField = skullMeta.getClass().getDeclaredField("profile");
                profileField.setAccessible(true);
                if (profileField.getType().getSimpleName().contains("ResolvableProfile")) {
                    Constructor<?> resolvableProfileConstructor = Class.forName("net.minecraft.world.item.component.ResolvableProfile")
                            .getDeclaredConstructor(GameProfile.class);
                    resolvableProfileConstructor.setAccessible(true);
                    Object resolvableProfileInstance = resolvableProfileConstructor.newInstance(gameProfile);
                    profileField.set(skullMeta, resolvableProfileInstance);
                } else {
                    profileField.set(skullMeta, gameProfile);
                }
            }
        } catch (NoSuchMethodError | IllegalAccessException | NoSuchFieldException | InstantiationException |
                 java.lang.reflect.InvocationTargetException | ClassNotFoundException | NoSuchMethodException exception) {
            try {
                dev.cwhead.GravesX.util.SkinTextureUtil_post_1_21_9.setSkullBlockTexture(skullMeta, name, base64);
            } catch (Throwable fallbackFailure) {
                Bukkit.getLogger().warning("Failed to set the SkullMeta texture. Cause: " +
                        (exception.getCause() != null ? exception.getCause() : exception).toString());
            }
        }
    }

    /**
     * Retrieves the skin texture signature of an Entity.
     *
     * @param entity The entity from which to get the signature.
     * @return The texture signature, or null if not found or the entity is not a player.
     */
    public static String getSignature(Entity entity) {
        return entity instanceof Player player ? getSignature(getPlayerGameProfile(player)) : null;
    }

    /**
     * Retrieves the texture of an Entity.
     *
     * @param entity The entity from which to get the texture.
     * @return The Base64 encoded texture string, or null if not found.
     */
    public static String getTexture(Entity entity) {
        if (entity instanceof Player) {
            return getTexture(getPlayerGameProfile((Player) entity));
        } else {
            Plugin skullTextureAPIPlugin = Bukkit.getServer().getPluginManager().getPlugin("SkullTextureAPI");

            if (skullTextureAPIPlugin != null && skullTextureAPIPlugin.isEnabled()
                    && skullTextureAPIPlugin instanceof SkullTextureAPI) {
                try {
                    String base64 = SkullTextureAPI.getTexture(entity);

                    if (base64 != null && !base64.equals("")) {
                        return base64;
                    }
                } catch (NoSuchMethodError ignored) {
                }
            }
        }

        return null;
    }

    /**
     * Reads the texture of a skull item from its meta's {@code profile} field.
     *
     * @param skullMeta the skull meta
     * @return the Base64 "textures" value, or null if none
     */
    public static String getSkullTexture(SkullMeta skullMeta) {
        try {
            Field profileField = skullMeta.getClass().getDeclaredField("profile");
            profileField.setAccessible(true);
            return getTexture(resolveGameProfile(profileField.get(skullMeta)));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            Bukkit.getLogger().warning("Failed to read the SkullMeta texture. Cause: " + exception);
            return null;
        }
    }

    /**
     * Returns the first "textures" property value of a GameProfile, handling both the
     * {@code properties()}/{@code value()} and {@code getProperties()}/{@code getValue()} authlib APIs.
     *
     * @param gameProfile the profile (nullable)
     * @return the Base64 "textures" value, or null if none
     */
    public static String getTexture(GameProfile gameProfile) {
        Property property = getTexturesProperty(gameProfile);
        if (property == null) return null;
        try {
            return property.value();
        } catch (NoSuchMethodError ignored) {
            return property.getValue();
        }
    }

    /**
     * Returns the signature of the first "textures" property of a GameProfile, handling both the
     * {@code signature()} and {@code getSignature()} authlib APIs.
     *
     * @param gameProfile the profile (nullable)
     * @return the "textures" signature, or null if none
     */
    public static String getSignature(GameProfile gameProfile) {
        Property property = getTexturesProperty(gameProfile);
        if (property == null) return null;
        try {
            return property.signature();
        } catch (NoSuchMethodError ignored) {
            return property.getSignature();
        }
    }

    /**
     * Returns the first "textures" property of a GameProfile, handling both the
     * {@code properties()} and {@code getProperties()} authlib APIs.
     *
     * @param gameProfile the profile (nullable)
     * @return the property, or null if none
     */
    private static Property getTexturesProperty(GameProfile gameProfile) {
        if (gameProfile == null) return null;

        PropertyMap propertyMap;
        try {
            propertyMap = gameProfile.properties();
        } catch (NoSuchMethodError ignored) {
            propertyMap = gameProfile.getProperties();
        }

        if (propertyMap == null || !propertyMap.containsKey("textures")) return null;

        Collection<Property> propertyCollection = propertyMap.get("textures");
        return propertyCollection.isEmpty() ? null : propertyCollection.iterator().next();
    }

    /**
     * Resolves the {@link GameProfile} held in a skull's {@code profile} field.
     * <p>
     * Before 1.20.5 the field holds a GameProfile directly. From 1.20.5 it holds a
     * {@code ResolvableProfile} wrapping it (accessor {@code gameProfile()} up to 1.21.8,
     * {@code partialProfile()} from 1.21.9); other mappings are unwrapped by return/field type.
     *
     * @param profileObject value of the {@code profile} field (nullable)
     * @return the GameProfile, or null if none could be found
     */
    public static GameProfile resolveGameProfile(Object profileObject) {
        if (profileObject == null) return null;
        if (profileObject instanceof GameProfile gameProfile) return gameProfile;

        for (String name : new String[]{"partialProfile", "gameProfile"}) {
            try {
                Object result = profileObject.getClass().getMethod(name).invoke(profileObject);
                if (result instanceof GameProfile gameProfile) return gameProfile;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }

        for (Class<?> type = profileObject.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.getParameterCount() == 0 && GameProfile.class.isAssignableFrom(method.getReturnType())) {
                    try {
                        method.setAccessible(true);
                        if (method.invoke(profileObject) instanceof GameProfile gameProfile) return gameProfile;
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                    }
                }
            }
            for (Field field : type.getDeclaredFields()) {
                if (GameProfile.class.isAssignableFrom(field.getType())) {
                    try {
                        field.setAccessible(true);
                        if (field.get(profileObject) instanceof GameProfile gameProfile) return gameProfile;
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                    }
                }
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
    public static GameProfile getPlayerGameProfile(Player player) {
        try {
            Object playerObject = player.getClass().getMethod("getHandle").invoke(player);

            if (GAMEPROFILE_METHOD == null) {
                findGameProfileMethod(playerObject);
            }

            if (GAMEPROFILE_METHOD != null && !GAMEPROFILE_METHOD.equals("")) {
                Method gameProfile = playerObject.getClass().getMethod(GAMEPROFILE_METHOD);
                gameProfile.setAccessible(true);
                return (GameProfile) gameProfile.invoke(playerObject);
            }
        } catch (ReflectiveOperationException ignored) {
        }

        return null;
    }

    /**
     * Finds and sets the method name for retrieving a GameProfile.
     *
     * @param playerObject The player object from which to find the method.
     */
    private static void findGameProfileMethod(Object playerObject) {
        for (Method method : playerObject.getClass().getMethods()) {
            if (method.getReturnType().getName().endsWith("GameProfile")) {
                GAMEPROFILE_METHOD = method.getName();
                return;
            }
        }

        GAMEPROFILE_METHOD = "";
    }
}