package dev.cwhead.GravesX.util;

import com.mojang.authlib.GameProfile;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class Paper26CompatibilityTest {

    @Test
    void sanitizesLongBedrockAndMobProfileNamesForPaper26() {
        assertNull(SkinTextureUtil_post_1_21_9.sanitizeProfileName(null));
        assertNull(SkinTextureUtil_post_1_21_9.sanitizeProfileName("   ...   "));
        assertEquals("Alex", SkinTextureUtil_post_1_21_9.sanitizeProfileName("Alex"));
        assertEquals("BedrockPlayer123", SkinTextureUtil_post_1_21_9.sanitizeProfileName(".BedrockPlayer123456789"));
        assertEquals("ZombieVillager", SkinTextureUtil_post_1_21_9.sanitizeProfileName("Zombie Villager!"));
        assertTrue(SkinTextureUtil_post_1_21_9.sanitizeProfileName(".VeryLongFloodgateGamertag99").length() <= 16);
    }

    @Test
    void playerHeadUtilUnwrapsResolvableProfileWrapper() {
        GameProfile inner = new GameProfile(UUID.randomUUID(), "TestPlayer");
        Object wrapper = new Object() {
            @SuppressWarnings("unused")
            public GameProfile partialProfile() {
                return inner;
            }
        };

        assertSame(inner, PlayerHeadUtil.unwrapProfileObject(wrapper));
        assertSame(inner, PlayerHeadUtil.unwrapProfileObject(inner));
        assertNull(PlayerHeadUtil.unwrapProfileObject(null));
    }
}
