package dev.cwhead.GravesX.integration;

import com.viaversion.viaversion.api.Via;
import com.viaversion.viaversion.api.ViaAPI;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;

import java.util.UUID;

/**
 * Classloader-isolated bridge to the ViaVersion API.
 * Must only be touched after verifying the {@code ViaVersion} plugin is enabled.
 */
final class ViaVersionBridge {
    private ViaVersionBridge() {}

    @SuppressWarnings("unchecked")
    static int protocolVersion(UUID uuid) {
        if (uuid == null) {
            return -1;
        }
        ViaAPI<Object> api = Via.getAPI();
        if (api == null) {
            return -1;
        }
        try {
            ProtocolVersion version = api.getPlayerProtocolVersion(uuid);
            if (version != null && version.isKnown()) {
                return version.getVersion();
            }
        } catch (Throwable ignored) {
            // Fall through to legacy int accessor
        }
        return api.getPlayerVersion(uuid);
    }

    @SuppressWarnings("unchecked")
    static String protocolName(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        ViaAPI<Object> api = Via.getAPI();
        if (api == null) {
            return null;
        }
        try {
            ProtocolVersion version = api.getPlayerProtocolVersion(uuid);
            return (version != null && version.isKnown()) ? version.getName() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
