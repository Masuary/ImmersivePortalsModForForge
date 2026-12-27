package qouteall.imm_ptl.core.compat.vault_hunters;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import qouteall.imm_ptl.core.compat.vault_hunters.VaultPreviewRules.Mode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultPreviewRulesTest {

    @AfterEach
    void restoreDefaults() {
        VaultPreviewRules.configure(Mode.untilBroken, 5);
    }

    @Test
    void aLitWallFramePreviewsItsVaultUnlessTurnedOff() {
        assertTrue(VaultPreviewRules.shouldPreview(Mode.untilBroken, false, false, false, false, "cake"));
        assertTrue(VaultPreviewRules.shouldPreview(Mode.untilRestart, false, false, false, false, "cake"));
        assertTrue(VaultPreviewRules.shouldPreview(Mode.timeout, false, false, false, false, "cake"));
        assertFalse(VaultPreviewRules.shouldPreview(Mode.off, false, false, false, false, "cake"));
    }

    @Test
    void floorFramesPlainFramesChallengeCrystalsAndDisabledVaultsKeepTheFirstTouch() {
        assertFalse(VaultPreviewRules.shouldPreview(Mode.untilBroken, true, false, false, false, "cake"));
        assertFalse(VaultPreviewRules.shouldPreview(Mode.untilBroken, false, true, false, false, "cake"));
        assertFalse(VaultPreviewRules.shouldPreview(Mode.untilBroken, false, false, true, false, "cake"));
        assertFalse(VaultPreviewRules.shouldPreview(Mode.untilBroken, false, false, false, true, "cake"));
    }

    @Test
    void woldsObjectivesThatStartWithoutRunnersKeepTheFirstTouch() {
        assertFalse(VaultPreviewRules.shouldPreview(Mode.untilBroken, false, false, false, false, "corrupted"));
        assertFalse(VaultPreviewRules.shouldPreview(Mode.untilBroken, false, false, false, false, "hyper"));
        assertTrue(VaultPreviewRules.shouldPreview(Mode.untilBroken, false, false, false, false, "scavenger"));
    }

    @Test
    void objectivesWithoutEntrancePortalKeepTheFirstTouch() {
        assertTrue(VaultPreviewRules.hasNoEntrancePortal("raid"));
        assertTrue(VaultPreviewRules.hasNoEntrancePortal("rebirth"));
        assertFalse(VaultPreviewRules.hasNoEntrancePortal("cake"));
        assertFalse(VaultPreviewRules.shouldPreview(Mode.untilBroken, false, false, false, false, "raid"));
        assertFalse(VaultPreviewRules.shouldPreview(Mode.untilBroken, false, false, false, false, "rebirth"));
    }

    @Test
    void onlyHiddenFiniteNonPersonalClocksAreRestored() {
        assertTrue(VaultPreviewRules.shouldRestoreHiddenClock(false, false, "cake"));
        assertTrue(VaultPreviewRules.shouldRestoreHiddenClock(false, false, ""));
        assertFalse(VaultPreviewRules.shouldRestoreHiddenClock(true, false, "cake"));
        assertFalse(VaultPreviewRules.shouldRestoreHiddenClock(false, true, "cake"));
        assertFalse(VaultPreviewRules.shouldRestoreHiddenClock(false, true, "raid"));
        assertFalse(VaultPreviewRules.shouldRestoreHiddenClock(false, false, "personal"));
    }

    @Test
    void onlyTheTimeoutModeExpiresAfterItsMinutes() {
        long created = 1000;
        long fiveMinutesLater = created + 5L * VaultPreviewRules.TICKS_PER_MINUTE;
        assertFalse(VaultPreviewRules.isExpired(Mode.timeout, 5, created, fiveMinutesLater - 1));
        assertTrue(VaultPreviewRules.isExpired(Mode.timeout, 5, created, fiveMinutesLater));
        assertFalse(VaultPreviewRules.isExpired(Mode.untilBroken, 5, created, fiveMinutesLater * 100));
        assertFalse(VaultPreviewRules.isExpired(Mode.untilRestart, 5, created, fiveMinutesLater * 100));
    }

    @Test
    void untilRestartAndOffDropLeftoverPreviewsAtStartup() {
        assertTrue(VaultPreviewRules.isDroppedAtStartup(Mode.untilRestart));
        assertTrue(VaultPreviewRules.isDroppedAtStartup(Mode.off));
        assertFalse(VaultPreviewRules.isDroppedAtStartup(Mode.untilBroken));
        assertFalse(VaultPreviewRules.isDroppedAtStartup(Mode.timeout));
    }

    @Test
    void aTimeoutBelowOneMinuteIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> VaultPreviewRules.configure(Mode.timeout, 0));
    }

    @Test
    void configureUpdatesModeAndTimeoutAtomically() {
        VaultPreviewRules.configure(Mode.timeout, 2);
        assertEquals(Mode.timeout, VaultPreviewRules.getMode());
        long created = 500;
        long twoMinutesLater = created + 2L * VaultPreviewRules.TICKS_PER_MINUTE;
        assertFalse(VaultPreviewRules.isExpiredNow(created, twoMinutesLater - 1));
        assertTrue(VaultPreviewRules.isExpiredNow(created, twoMinutesLater));
    }
}
