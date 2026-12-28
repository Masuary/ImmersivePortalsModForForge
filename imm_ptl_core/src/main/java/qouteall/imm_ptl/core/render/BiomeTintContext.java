package qouteall.imm_ptl.core.render;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayDeque;

public final class BiomeTintContext {
    private static final ThreadLocal<ArrayDeque<ResourceLocation>> DIMENSION_STACK =
        ThreadLocal.withInitial(ArrayDeque::new);

    private BiomeTintContext() {
    }

    public static void push(@Nullable Level level) {
        if (level != null) {
            push(level.dimension());
        }
    }

    public static void push(@Nullable ResourceKey<Level> dimension) {
        if (dimension != null) {
            push(dimension.location());
        }
    }

    public static void push(@Nullable ResourceLocation dimensionId) {
        if (dimensionId != null) {
            DIMENSION_STACK.get().push(dimensionId);
        }
    }

    public static void pop(@Nullable Level level) {
        if (level != null) {
            pop(level.dimension());
        }
    }

    public static void pop(@Nullable ResourceKey<Level> dimension) {
        if (dimension != null) {
            pop(dimension.location());
        }
    }

    public static void pop(@Nullable ResourceLocation dimensionId) {
        if (dimensionId == null) {
            return;
        }
        ArrayDeque<ResourceLocation> stack = DIMENSION_STACK.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
    }

    public static void clear() {
        DIMENSION_STACK.get().clear();
    }

    @Nullable
    public static ResourceLocation currentDimension() {
        ArrayDeque<ResourceLocation> stack = DIMENSION_STACK.get();
        return stack.isEmpty() ? null : stack.peek();
    }

    @Nullable
    public static ResourceLocation resolveEffectiveDimension(
        @Nullable ResourceLocation boundDimension,
        boolean isRenderThread,
        @Nullable ResourceLocation activeClientDimension
    ) {
        if (boundDimension != null) {
            return boundDimension;
        }
        return isRenderThread ? activeClientDimension : null;
    }
}
