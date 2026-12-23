package dev.cwhead.GravesX.integration;

import org.junit.jupiter.api.Test;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CrossplaySupportTest {

    @Test
    void loadsWithOptionalCrossplayPackagesBlocked() throws Exception {
        URL classesDir = CrossplaySupport.class.getProtectionDomain().getCodeSource().getLocation();
        ClassLoader blockingParent = new ClassLoader(CrossplaySupport.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("org.geysermc.") || name.startsWith("com.viaversion.")) {
                    throw new ClassNotFoundException("Blocked optional crossplay class: " + name);
                }
                return super.loadClass(name, resolve);
            }
        };
        try (URLClassLoader isolated = new URLClassLoader(new URL[]{classesDir}, blockingParent) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.equals(CrossplaySupport.class.getName())
                        || name.startsWith(CrossplaySupport.class.getName() + "$")
                        || name.equals(BedrockGraveForms.class.getName())
                        || name.startsWith(BedrockGraveForms.class.getName() + "$")) {
                    synchronized (getClassLoadingLock(name)) {
                        Class<?> c = findLoadedClass(name);
                        if (c == null) {
                            c = findClass(name);
                        }
                        if (resolve) {
                            resolveClass(c);
                        }
                        return c;
                    }
                }
                return super.loadClass(name, resolve);
            }
        }) {
            Class<?> supportCls = isolated.loadClass(CrossplaySupport.class.getName());
            Object support = supportCls.getConstructor(com.ranull.graves.Graves.class).newInstance((Object) null);
            assertEquals("none", supportCls.getMethod("getSummary").invoke(support));
            assertEquals(Boolean.FALSE, supportCls.getMethod("formsUsable").invoke(support));

            Class<?> formsCls = isolated.loadClass(BedrockGraveForms.class.getName());
            Object forms = formsCls.getConstructor(com.ranull.graves.Graves.class, supportCls).newInstance(null, support);
            assertNotNull(forms);
        }
    }

    @Test
    void loadsAndDegradesGracefullyWithoutOptionalPlugins() {
        CrossplaySupport support = new CrossplaySupport(null);

        assertFalse(support.hasFloodgate());
        assertFalse(support.hasGeyser());
        assertFalse(support.hasViaVersion());
        assertFalse(support.hasBedrockBridge());
        assertFalse(support.formsUsable());
        assertFalse(support.shouldUseBedrockForms(null));
        assertFalse(support.isBedrockPlayer(null));
        assertEquals(-1, support.getProtocolVersion((org.bukkit.entity.Player) null));
        assertEquals("none", support.getSummary());
        assertFalse(support.sendSimpleForm(null, "Title", "Content", List.of(), null));
        assertFalse(support.sendModalForm(null, "Title", "Content", "Yes", "No", () -> {}, null));
        assertNotNull(new BedrockGraveForms(null, support));
    }

    @Test
    void protocolThresholdsAndParticleFallbacksWork() {
        assertTrue(CrossplaySupport.supportsHexColors(-1));
        assertTrue(CrossplaySupport.supportsHexColors(CrossplaySupport.PROTOCOL_HEX_COLORS));
        assertFalse(CrossplaySupport.supportsHexColors(CrossplaySupport.PROTOCOL_HEX_COLORS - 1));

        assertTrue(CrossplaySupport.supportsDisplayEntities(CrossplaySupport.PROTOCOL_DISPLAY_ENTITIES));
        assertFalse(CrossplaySupport.supportsDisplayEntities(CrossplaySupport.PROTOCOL_DISPLAY_ENTITIES - 1));

        assertTrue(CrossplaySupport.supportsParticle(CrossplaySupport.PROTOCOL_TRAIL_PARTICLE, "TRAIL"));
        assertFalse(CrossplaySupport.supportsParticle(CrossplaySupport.PROTOCOL_PARTICLE_1_20_5, "TRAIL"));
        assertEquals("FLAME", CrossplaySupport.fallbackParticleName("TRAIL", CrossplaySupport.PROTOCOL_PARTICLE_1_20_5));
        assertEquals("TRAIL", CrossplaySupport.fallbackParticleName("TRAIL", CrossplaySupport.PROTOCOL_TRAIL_PARTICLE));
        assertEquals("FLAME", CrossplaySupport.fallbackParticleName("TINTED_LEAVES", CrossplaySupport.PROTOCOL_TRAIL_PARTICLE));
        assertEquals("FLAME", CrossplaySupport.fallbackParticleName("SCULK_CHARGE", CrossplaySupport.PROTOCOL_HEX_COLORS));
        assertEquals("HEART", CrossplaySupport.fallbackParticleName("HEART", CrossplaySupport.PROTOCOL_HEX_COLORS));
    }

    @Test
    void downgradesLegacyAndAmpersandHexColors() {
        String bungeeRed = "§x§f§f§5§5§5§5Hello";
        String downgradedBungee = CrossplaySupport.downgradeLegacyHex(bungeeRed);
        assertEquals("§cHello", downgradedBungee);

        String ampGreen = "&#55ff55World";
        String downgradedAmp = CrossplaySupport.downgradeLegacyHex(ampGreen);
        assertEquals("§aWorld", downgradedAmp);
    }

    @Test
    void formatsButtonsBackendsAndClientDescriptions() {
        assertEquals("Grave #1", CrossplaySupport.formatButtonLabel("Grave #1", null));
        assertEquals("Grave #1\n§7world (10, 64, -5)", CrossplaySupport.formatButtonLabel("Grave #1", "world (10, 64, -5)"));
        assertEquals("Grave #1\n§aReady", CrossplaySupport.formatButtonLabel("Grave #1", "§aReady"));

        assertEquals("none", CrossplaySupport.formatBackends(false, false, false));
        assertEquals("Floodgate + Geyser + ViaVersion", CrossplaySupport.formatBackends(true, true, true));

        assertEquals("Bedrock (Floodgate, ANDROID, TOUCH)",
                CrossplaySupport.formatClientDescription(CrossplaySupport.BedrockBackend.FLOODGATE, "ANDROID", "TOUCH", -1, null));
        assertEquals("Java (1.21.4 / protocol 769)",
                CrossplaySupport.formatClientDescription(null, null, null, 769, "1.21.4"));
        assertEquals("Java",
                CrossplaySupport.formatClientDescription(null, null, null, -1, null));
    }
}
