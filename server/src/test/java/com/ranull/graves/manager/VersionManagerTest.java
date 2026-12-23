package com.ranull.graves.manager;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VersionManagerTest {

    @Test
    void paper26_4_1WithoutSpigotConfigIsDetectedAsPaperNotBukkit() {
        // Paper 26.4 / 26.4.1 removed org.spigotmc.SpigotConfig (spigot=false, paper=true)
        VersionManager vm = new VersionManager(
                "26.4.1-88-abcdef0 (MC: 26.4.1)",
                "26.4.1-R0.1-SNAPSHOT",
                false,
                false,
                false,
                true,
                false
        );

        assertTrue(vm.isPaper(), "Paper 26.4.1 must report isPaper=true");
        assertFalse(vm.isBukkit(), "Paper 26.4.1 without SpigotConfig must NOT report isBukkit=true");
        assertFalse(vm.isLegacyVersion());
        assertEquals("26.4.1", vm.getMinecraftVersion());
        assertEquals(26, vm.getMajorVersion());
        assertEquals(4, vm.getMinorVersion());
        assertEquals(1, vm.getPatchVersion());
        assertTrue(vm.isAtLeast(26, 4, 1));
        assertTrue(vm.isAtLeast(26, 4, 0));
        assertTrue(vm.isAtLeast(26, 3, 0));
        assertTrue(vm.isAtLeast(1, 21, 9));
        assertTrue(vm.hasHexColors(), "Paper 26.4.1 must keep hex color support");
        assertTrue(vm.hasBlockData());
        assertTrue(vm.hasPersistentData());
        assertTrue(vm.hasCompassMeta());
        assertTrue(vm.hasParticle());
        assertTrue(vm.isPost1_20_5());
        assertTrue(vm.isPost1_21_9());
        assertTrue(vm.isHasTextDisplays());
    }

    @Test
    void paper26_3CapabilitiesAndVersionParsing() {
        VersionManager vm = new VersionManager(
                "26.3-277-deadbeef (MC: 26.3)",
                "26.3-R0.1-SNAPSHOT",
                false,
                false,
                false,
                true,
                true
        );

        assertTrue(vm.isPaper());
        assertFalse(vm.isBukkit());
        assertEquals("26.3", vm.getMinecraftVersion());
        assertEquals(26, vm.getMajorVersion());
        assertEquals(3, vm.getMinorVersion());
        assertEquals(0, vm.getPatchVersion());
        assertTrue(vm.isAtLeast(26, 3, 0));
        assertFalse(vm.isAtLeast(26, 4, 0));
        assertTrue(vm.isPost1_20_5());
        assertTrue(vm.isPost1_21_9());
        assertTrue(vm.isHasTextDisplays());
        assertTrue(vm.hasHexColors());
    }

    @Test
    void folia26_4_1ImpliesPaperAndNotBukkit() {
        VersionManager vm = new VersionManager(
                "26.4.1-12-folia (MC: 26.4.1)",
                "26.4.1-R0.1-SNAPSHOT",
                false,
                true,
                false,
                false,
                false
        );

        assertTrue(vm.isFolia());
        assertTrue(vm.isPaper());
        assertFalse(vm.isBukkit());
        assertTrue(vm.hasHexColors());
        assertTrue(vm.isPost1_21_9());
    }

    @Test
    void classicVersionsSetFeatureThresholdsAccurately() {
        VersionManager v1_20_4 = new VersionManager(
                "git-Paper-496 (MC: 1.20.4)",
                "1.20.4-R0.1-SNAPSHOT",
                false, false, false, true, true
        );
        assertFalse(v1_20_4.isPost1_20_5());
        assertFalse(v1_20_4.isPost1_21_9());
        assertTrue(v1_20_4.isHasTextDisplays());

        VersionManager v1_21_4 = new VersionManager(
                "1.21.4-222-abc (MC: 1.21.4)",
                "1.21.4-R0.1-SNAPSHOT",
                false, false, false, true, true
        );
        assertTrue(v1_21_4.isPost1_20_5());
        assertFalse(v1_21_4.isPost1_21_9());

        VersionManager v1_21_9 = new VersionManager(
                "1.21.9-10-abc (MC: 1.21.9)",
                "1.21.9-R0.1-SNAPSHOT",
                false, false, false, true, true
        );
        assertTrue(v1_21_9.isPost1_20_5());
        assertTrue(v1_21_9.isPost1_21_9());

        VersionManager plainCraftBukkit = new VersionManager(
                "v1_16_R3",
                "1.16.5-R0.1-SNAPSHOT",
                true, false, false, false, false
        );
        assertTrue(plainCraftBukkit.isBukkit());
        assertFalse(plainCraftBukkit.hasHexColors());
    }

    @Test
    void parsesVersionFromServerStringFallback() {
        int[] fromParens = VersionManager.parseMinecraftVersion(null, "git-Paper-88 (MC: 26.4.1)");
        assertArrayEquals(new int[]{26, 4, 1}, fromParens);

        int[] twoPart = VersionManager.parseMinecraftVersion(null, "26.3-255-abc");
        assertArrayEquals(new int[]{26, 3, 0}, twoPart);
    }
}
