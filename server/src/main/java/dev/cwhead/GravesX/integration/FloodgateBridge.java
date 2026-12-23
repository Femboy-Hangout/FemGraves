package dev.cwhead.GravesX.integration;

import org.geysermc.cumulus.form.Form;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

import java.util.UUID;

/**
 * Classloader-isolated bridge to the Floodgate API.
 * Must only be touched after verifying the {@code floodgate} plugin is enabled.
 */
final class FloodgateBridge {
    private FloodgateBridge() {}

    static boolean isFloodgatePlayer(UUID uuid) {
        FloodgateApi api = FloodgateApi.getInstance();
        return api != null && uuid != null && api.isFloodgatePlayer(uuid);
    }

    static boolean isFloodgateId(UUID uuid) {
        FloodgateApi api = FloodgateApi.getInstance();
        return api != null && uuid != null && api.isFloodgateId(uuid);
    }

    static UUID getCorrectUniqueId(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        FloodgateApi api = FloodgateApi.getInstance();
        if (api == null || !api.isFloodgateId(uuid)) {
            return uuid;
        }
        FloodgatePlayer player = api.getPlayer(uuid);
        return player != null ? player.getCorrectUniqueId() : uuid;
    }

    static boolean sendForm(UUID uuid, Form form) {
        FloodgateApi api = FloodgateApi.getInstance();
        return api != null && uuid != null && form != null && api.sendForm(uuid, form);
    }

    static String[] clientInfo(UUID uuid) {
        FloodgateApi api = FloodgateApi.getInstance();
        if (api == null || uuid == null) {
            return new String[]{null, null};
        }
        FloodgatePlayer player = api.getPlayer(uuid);
        if (player == null) {
            return new String[]{null, null};
        }
        String device = player.getDeviceOs() != null ? player.getDeviceOs().toString() : null;
        String input = player.getInputMode() != null ? player.getInputMode().toString() : null;
        return new String[]{device, input};
    }
}
