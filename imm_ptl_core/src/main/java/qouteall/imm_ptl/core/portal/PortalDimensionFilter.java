package qouteall.imm_ptl.core.portal;

import net.minecraft.ResourceLocationException;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The server's switch to turn portals off for some dimensions (config {@code portalDisabledDimensions}): a portal in or
 * into a listed dimension is not shown to players, loads no chunks remotely and teleports nothing. An entry is a
 * dimension id ({@code namespace:path}) or a whole namespace ({@code namespace}).
 */
public final class PortalDimensionFilter {
    private record FilterState(Set<ResourceLocation> dimensions, Set<String> namespaces) {
        private static final FilterState EMPTY = new FilterState(Set.of(), Set.of());
    }

    private static volatile FilterState state = FilterState.EMPTY;

    private PortalDimensionFilter() {
    }

    public static boolean isValidEntry(Object entry) {
        if (!(entry instanceof String text) || text.isEmpty()) {
            return false;
        }
        return ResourceLocation.isValidResourceLocation(text.contains(":") ? text : text + ":dimension");
    }

    public static void configure(List<? extends String> entries) {
        for (String entry : entries) {
            if (!isValidEntry(entry)) {
                throw new ResourceLocationException("Not a dimension id or namespace in portalDisabledDimensions: " + entry);
            }
        }
        Set<ResourceLocation> dimensions = entries.stream().filter(entry -> entry.contains(":"))
            .map(ResourceLocation::new).collect(Collectors.toUnmodifiableSet());
        Set<String> namespaces = entries.stream().filter(entry -> !entry.contains(":"))
            .collect(Collectors.toUnmodifiableSet());
        state = new FilterState(dimensions, namespaces);
    }

    public static boolean isDisabled(ResourceLocation dimension) {
        FilterState current = state;
        return current.dimensions().contains(dimension) || current.namespaces().contains(dimension.getNamespace());
    }

    public static boolean isPortalDisabled(ResourceKey<Level> from, ResourceKey<Level> to) {
        return isDisabled(from.location()) || isDisabled(to.location());
    }
}
