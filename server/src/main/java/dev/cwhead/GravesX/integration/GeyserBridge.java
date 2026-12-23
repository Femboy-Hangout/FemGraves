package dev.cwhead.GravesX.integration;

import org.geysermc.cumulus.form.Form;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.connection.GeyserConnection;

import java.util.UUID;

/**
 * Classloader-isolated bridge to the Geyser-Spigot API.
 * Must only be touched after verifying the {@code Geyser-Spigot} plugin is enabled.
 */
final class GeyserBridge {
    private GeyserBridge() {}

    static boolean isBedrockPlayer(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        GeyserApi api = GeyserApi.api();
        return api != null && api.isBedrockPlayer(uuid);
    }

    static boolean sendForm(UUID uuid, Form form) {
        if (uuid == null || form == null) {
            return false;
        }
        GeyserApi api = GeyserApi.api();
        return api != null && api.sendForm(uuid, form);
    }

    static String[] clientInfo(UUID uuid) {
        if (uuid == null) {
            return new String[]{null, null};
        }
        GeyserApi api = GeyserApi.api();
        if (api == null) {
            return new String[]{null, null};
        }
        GeyserConnection connection = api.connectionByUuid(uuid);
        if (connection == null) {
            return new String[]{null, null};
        }
        String device = connection.platform() != null ? connection.platform().toString() : null;
        String input = connection.inputMode() != null ? connection.inputMode().toString() : null;
        return new String[]{device, input};
    }
}
