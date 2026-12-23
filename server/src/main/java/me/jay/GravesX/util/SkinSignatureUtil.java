package me.jay.GravesX.util;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.Collection;

public final class SkinSignatureUtil {
    private SkinSignatureUtil() {}

    private static volatile String GAMEPROFILE_METHOD;

    public static String getSignature(Entity entity) {
        if (entity instanceof Player player) {
            // 1. Paper PlayerProfile API (zero NMS reflection on Paper 1.20.5+ / 26.3 / 26.4.1)
            String paperSig = getPaperSignature(player);
            if (paperSig != null) {
                return paperSig;
            }

            // 2. Legacy CraftPlayer#getHandle fallback
            GameProfile gameProfile = getPlayerGameProfile(player);

            if (gameProfile != null) {
                try {
                    PropertyMap propertyMap = gameProfile.properties();

                    if (propertyMap.containsKey("textures")) {
                        Collection<Property> propertyCollection = propertyMap.get("textures");

                        try {
                            return !propertyCollection.isEmpty()
                                    ? propertyCollection.stream().findFirst().get().signature() : null;

                        } catch (NoSuchMethodError blah) {
                            return !propertyCollection.isEmpty()
                                    ? propertyCollection.stream().findFirst().get().getSignature() : null;
                        }
                    }
                } catch (NoSuchMethodError bleh) {
                    PropertyMap propertyMap = gameProfile.getProperties();

                    if (propertyMap.containsKey("textures")) {
                        Collection<Property> propertyCollection = propertyMap.get("textures");

                        try {
                            return !propertyCollection.isEmpty()
                                    ? propertyCollection.stream().findFirst().get().signature() : null;

                        } catch (NoSuchMethodError blah) {
                            return !propertyCollection.isEmpty()
                                    ? propertyCollection.stream().findFirst().get().getSignature() : null;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static String getPaperSignature(Player player) {
        try {
            Object profile = player.getClass().getMethod("getPlayerProfile").invoke(player);
            if (profile == null) return null;
            Object propsObj = profile.getClass().getMethod("getProperties").invoke(profile);
            if (propsObj instanceof Collection<?> props) {
                for (Object prop : props) {
                    if (prop == null) continue;
                    Object name = prop.getClass().getMethod("getName").invoke(prop);
                    if ("textures".equals(name)) {
                        Object sig = prop.getClass().getMethod("getSignature").invoke(prop);
                        if (sig != null && !sig.toString().isEmpty()) {
                            return sig.toString();
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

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