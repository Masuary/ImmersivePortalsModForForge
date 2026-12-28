package qouteall.imm_ptl.core.render;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BiomeTintContextTest {
    private static final ResourceLocation OVERWORLD = new ResourceLocation("minecraft", "overworld");
    private static final ResourceLocation VAULT = new ResourceLocation("the_vault", "vault_test");

    @AfterEach
    void tearDown() {
        BiomeTintContext.clear();
    }

    @Test
    void emptyStackReturnsNullAndPopOnEmptyIsSafe() {
        assertNull(BiomeTintContext.currentDimension());
        BiomeTintContext.pop(OVERWORLD);
        BiomeTintContext.pop((ResourceLocation) null);
        assertNull(BiomeTintContext.currentDimension());
    }

    @Test
    void pushAndPopNestProperly() {
        BiomeTintContext.push(OVERWORLD);
        assertEquals(OVERWORLD, BiomeTintContext.currentDimension());

        BiomeTintContext.push(VAULT);
        assertEquals(VAULT, BiomeTintContext.currentDimension());

        BiomeTintContext.pop(VAULT);
        assertEquals(OVERWORLD, BiomeTintContext.currentDimension());

        BiomeTintContext.pop(OVERWORLD);
        assertNull(BiomeTintContext.currentDimension());
    }

    @Test
    void nullPushIsIgnoredAndClearEmptiesStack() {
        BiomeTintContext.push((Level) null);
        BiomeTintContext.push((ResourceLocation) null);
        assertNull(BiomeTintContext.currentDimension());

        BiomeTintContext.push(OVERWORLD);
        BiomeTintContext.push(VAULT);
        BiomeTintContext.clear();
        assertNull(BiomeTintContext.currentDimension());
    }

    @Test
    void stacksAreIsolatedAcrossThreads() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch pushed = new CountDownLatch(2);
            CountDownLatch release = new CountDownLatch(1);

            Future<ResourceLocation> first = executor.submit(() -> {
                BiomeTintContext.push(OVERWORLD);
                pushed.countDown();
                release.await(5, TimeUnit.SECONDS);
                ResourceLocation seen = BiomeTintContext.currentDimension();
                BiomeTintContext.pop(OVERWORLD);
                return seen;
            });

            Future<ResourceLocation> second = executor.submit(() -> {
                BiomeTintContext.push(VAULT);
                pushed.countDown();
                release.await(5, TimeUnit.SECONDS);
                ResourceLocation seen = BiomeTintContext.currentDimension();
                BiomeTintContext.pop(VAULT);
                return seen;
            });

            pushed.await(5, TimeUnit.SECONDS);
            release.countDown();

            assertEquals(OVERWORLD, first.get(5, TimeUnit.SECONDS));
            assertEquals(VAULT, second.get(5, TimeUnit.SECONDS));
            assertNull(BiomeTintContext.currentDimension());
        }
        finally {
            executor.shutdownNow();
        }
    }

    @Test
    void resolveEffectiveDimensionHandlesBoundAndThreadState() {
        assertEquals(OVERWORLD, BiomeTintContext.resolveEffectiveDimension(OVERWORLD, true, VAULT));
        assertEquals(OVERWORLD, BiomeTintContext.resolveEffectiveDimension(OVERWORLD, false, VAULT));
        assertEquals(VAULT, BiomeTintContext.resolveEffectiveDimension(null, true, VAULT));
        assertNull(BiomeTintContext.resolveEffectiveDimension(null, true, null));
        assertNull(BiomeTintContext.resolveEffectiveDimension(null, false, VAULT));
        assertNull(BiomeTintContext.resolveEffectiveDimension(null, false, null));
    }
}
