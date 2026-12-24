package me.jay.GravesX.util;

import com.mojang.authlib.GameProfile;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.Collection;

/**
 * @deprecated Use {@link SkinTextureUtil} (or {@link dev.cwhead.GravesX.api.skin.SkinAPI}) instead.
 */
@Deprecated
public final class SkinSignatureUtil {
    private SkinSignatureUtil() {}

    /**
     * @deprecated Use {@link SkinTextureUtil#getSignature(Entity)}.
     */
    @Deprecated
    public static String getSignature(Entity entity) {
        if (entity instanceof Player player) {
            // 1. Paper PlayerProfile API (zero NMS reflection on Paper 1.20.5+ / 26.3 / 26.4.1)
            String paperSig = getPaperSignature(player);
            if (paperSig != null) {
                return paperSig;
            }
        }
        return SkinTextureUtil.getSignature(entity);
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

    /**
     * @deprecated Use {@link SkinTextureUtil#getPlayerGameProfile(Player)}.
     */
    @Deprecated
    public static GameProfile getPlayerGameProfile(Player player) {
        return SkinTextureUtil.getPlayerGameProfile(player);
    }
}
