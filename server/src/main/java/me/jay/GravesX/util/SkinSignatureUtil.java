package me.jay.GravesX.util;

import com.mojang.authlib.GameProfile;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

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
        return SkinTextureUtil.getSignature(entity);
    }

    /**
     * @deprecated Use {@link SkinTextureUtil#getPlayerGameProfile(Player)}.
     */
    @Deprecated
    public static GameProfile getPlayerGameProfile(Player player) {
        return SkinTextureUtil.getPlayerGameProfile(player);
    }
}
