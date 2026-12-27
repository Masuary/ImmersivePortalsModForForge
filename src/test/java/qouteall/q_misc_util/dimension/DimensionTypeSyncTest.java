package qouteall.q_misc_util.dimension;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DimensionTypeSyncTest {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final String VAULT_A = "the_vault:vault_a";
    private static final String VAULT_B = "the_vault:vault_b";

    @Test
    void mergesRegisteredAndDynamicVaultDimensionsWithoutMutatingInputs() {
        Set<String> registered = new HashSet<>(Set.of(OVERWORLD));
        Set<String> synced = new HashSet<>(Set.of(OVERWORLD, VAULT_A));

        Set<String> merged = DimensionTypeSync.mergeDimensionIds(registered, synced);

        assertEquals(Set.of(OVERWORLD, VAULT_A), merged);
        assertEquals(Set.of(OVERWORLD), registered);
        assertEquals(Set.of(OVERWORLD, VAULT_A), synced);
        assertFalse(merged.contains(VAULT_B));
    }

    @Test
    void handlesNullAndEmptySets() {
        assertTrue(DimensionTypeSync.mergeDimensionIds(null, null).isEmpty());
        assertEquals(Set.of(VAULT_A), DimensionTypeSync.mergeDimensionIds(null, Set.of(VAULT_A)));
        assertEquals(Set.of(OVERWORLD), DimensionTypeSync.mergeDimensionIds(Set.of(OVERWORLD), Set.of()));
    }
}
