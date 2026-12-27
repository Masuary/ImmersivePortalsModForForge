package qouteall.imm_ptl.core.compat.vault_hunters;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultThemeVisualsTest {
    @Test
    void isEmptyOnlyWhenAllFieldsNull() {
        VaultThemeVisuals empty = new VaultThemeVisuals(
            null, null, null, null, null, null, null, null, null, null, null, null
        );
        assertTrue(empty.isEmpty());

        VaultThemeVisuals withLight = new VaultThemeVisuals(
            0.054F, null, null, null, null, null, null, null, null, null, null, null
        );
        assertFalse(withLight.isEmpty());

        VaultThemeVisuals withFogEnd = new VaultThemeVisuals(
            null, null, null, null, null, null, null, null, null, null, null, 28.0F
        );
        assertFalse(withFogEnd.isEmpty());
    }

    @Test
    void computeBrightnessMatchesVaultRamp() {
        assertEquals(0.0F, VaultThemeVisuals.computeBrightness(0.0F, 0), 1.0e-6F);
        assertEquals(0.054F, VaultThemeVisuals.computeBrightness(0.054F, 0), 1.0e-6F);
        assertEquals(0.15F, VaultThemeVisuals.computeBrightness(0.15F, 0), 1.0e-6F);
        assertEquals(1.0F, VaultThemeVisuals.computeBrightness(1.0F, 0), 1.0e-6F);
        assertEquals(1.0F, VaultThemeVisuals.computeBrightness(0.0F, 15), 1.0e-6F);
        assertEquals(1.0F, VaultThemeVisuals.computeBrightness(0.054F, 15), 1.0e-6F);
        assertEquals(1.0F, VaultThemeVisuals.computeBrightness(1.0F, 15), 1.0e-6F);

        float midExpected = (0.5F / (4.0F - 1.5F));
        assertEquals(
            midExpected + 0.15F * (1.0F - midExpected),
            VaultThemeVisuals.computeBrightness(0.15F, 7) + (VaultThemeVisuals.computeBrightness(0.15F, 8) - VaultThemeVisuals.computeBrightness(0.15F, 7)) * 0.5F,
            0.03F
        );
    }

    @Test
    void computeBrightnessClampsLightLevels() {
        assertEquals(
            VaultThemeVisuals.computeBrightness(0.15F, 0),
            VaultThemeVisuals.computeBrightness(0.15F, -5),
            1.0e-6F
        );
        assertEquals(
            VaultThemeVisuals.computeBrightness(0.15F, 15),
            VaultThemeVisuals.computeBrightness(0.15F, 22),
            1.0e-6F
        );
    }

    @Test
    void computeShaderSkyLightMatchesAmbientAndCapsBeforeSunlight() {
        assertEquals(14, VaultThemeVisuals.computeShaderSkyLight(1.0F, 0));
        assertEquals(14, VaultThemeVisuals.computeShaderSkyLight(1.0F, 15));

        int gloomDark = VaultThemeVisuals.computeShaderSkyLight(0.054F, 0);
        int gloomBrazier = VaultThemeVisuals.computeShaderSkyLight(0.054F, 7);
        assertTrue(gloomDark <= 5);
        assertTrue(gloomBrazier > gloomDark);
        assertTrue(gloomBrazier < 12);
    }
}
