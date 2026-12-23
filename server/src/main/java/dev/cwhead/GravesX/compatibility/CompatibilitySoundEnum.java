package dev.cwhead.GravesX.compatibility;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Handles Compatibility for Sound Enums to prevent runtime errors on versions older than 1.21.2
 * and modern Paper 26.x registry-backed sounds.
 */
public class CompatibilitySoundEnum {

    /**
     * Retrieves the {@link Sound} value associated with the given sound name.
     *
     * <p>For Minecraft 1.21.2 and newer, this method resolves via {@code Sound.valueOf(String)} or
     * {@link Registry#SOUNDS} using a lowercase namespaced key. For versions older than 1.21.2,
     * it uses reflection to access the corresponding enum value.</p>
     *
     * <p>If the sound name does not exist in the sound constants or registry, or if an exception occurs during retrieval,
     * the method logs the error and returns {@code null}.</p>
     *
     * @param soundName The name of the sound to retrieve. This should be the name of the sound as a string
     *                  (e.g., "BLOCK_ANVIL_LAND" or "minecraft:block.anvil.land").
     * @return The corresponding {@link Sound} value, or {@code null} if the sound name is invalid or an error occurs.
     */
    public static Sound valueOf(String soundName) {
        if (soundName == null || soundName.isBlank()) {
            return null;
        }

        try {
            Method method = Sound.class.getMethod("valueOf", String.class);
            return (Sound) method.invoke(null, soundName.trim().toUpperCase(Locale.ROOT));
        } catch (Throwable ignored) {
            // Fall through to Registry lookup for Paper 1.21.2+ / 26.3 / 26.4.1 keys
        }

        try {
            String normalized = soundName.trim().toLowerCase(Locale.ROOT);
            NamespacedKey key = normalized.contains(":")
                    ? NamespacedKey.fromString(normalized)
                    : NamespacedKey.minecraft(normalized.replace('_', '.'));
            if (key != null) {
                Sound sound = Registry.SOUNDS.get(key);
                if (sound != null) {
                    return sound;
                }
            }
        } catch (Throwable ignored) {
        }

        Bukkit.getServer().getLogger().warning("[GravesX] Sound '" + soundName + "' could not be resolved on this server version.");
        return null;
    }
}