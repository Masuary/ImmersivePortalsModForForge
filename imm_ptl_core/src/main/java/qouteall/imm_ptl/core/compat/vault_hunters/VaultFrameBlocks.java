package qouteall.imm_ptl.core.compat.vault_hunters;

import iskallia.vault.block.VaultPortalBlock;
import iskallia.vault.block.entity.VaultPortalTileEntity;
import iskallia.vault.core.Version;
import iskallia.vault.core.data.key.ThemeKey;
import iskallia.vault.core.vault.PortalData;
import iskallia.vault.core.vault.Vault;
import iskallia.vault.core.vault.VaultRegistry;
import iskallia.vault.core.vault.WorldManager;
import iskallia.vault.core.vault.WorldRenderer;
import iskallia.vault.core.world.generator.theme.Theme;
import iskallia.vault.item.crystal.CrystalData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import qouteall.imm_ptl.core.compat.vault_hunters.VaultPortalGeometry.Opening;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

final class VaultFrameBlocks {
    private static final String PROPERTY_HORIZONTAL = "horizontal";
    private static final String NBT_OBJECTIVE = "Objective";
    private static final String NBT_TYPE = "type";
    private static final int MAX_FRAME_BLOCKS = 21 * 21;
    @Nullable
    private static final Method THEME_GET_FOG_START = findOptionalThemeMethod("getFogStart");
    @Nullable
    private static final Method THEME_GET_FOG_END = findOptionalThemeMethod("getFogEnd");

    private VaultFrameBlocks() {
    }

    static boolean isFloorFrame(BlockState frameState) {
        return frameState.getBlock().getStateDefinition().getProperty(PROPERTY_HORIZONTAL) instanceof BooleanProperty horizontal
            && frameState.getValue(horizontal);
    }

    @Nullable
    static CrystalData getCrystal(Level level, BlockPos portalBlock) {
        BlockEntity blockEntity = level.getBlockEntity(portalBlock);
        return blockEntity instanceof VaultPortalTileEntity tile ? tile.getData().orElse(null) : null;
    }

    @Nullable
    static UUID getVaultId(Level level, BlockPos pos) {
        CrystalData crystal = getCrystal(level, pos);
        return crystal == null ? null : crystal.getProperties().getVaultId();
    }

    static boolean isFrameOf(Level level, BlockPos portalBlock, UUID vaultId) {
        return vaultId.equals(getVaultId(level, portalBlock));
    }

    static String getObjectiveType(CrystalData crystal) {
        return crystal.writeNbt().map(nbt -> nbt.getCompound(NBT_OBJECTIVE).getString(NBT_TYPE)).orElse("");
    }

    static boolean isListener(Vault vault, ServerPlayer player) {
        return vault.getOptional(Vault.LISTENERS)
            .map(listeners -> listeners.contains(player.getUUID()))
            .orElse(false);
    }

    @Nullable
    static VaultThemeVisuals extractThemeVisuals(Vault vault, WorldManager worldManager) {
        WorldRenderer renderer = worldManager.getOptional(WorldManager.RENDERER).orElse(null);
        Theme theme = resolveTheme(vault, worldManager);
        Float fogStart = invokeOptionalFloat(theme, THEME_GET_FOG_START);
        Float fogEnd = invokeOptionalFloat(theme, THEME_GET_FOG_END);
        VaultThemeVisuals visuals = new VaultThemeVisuals(
            renderer == null ? null : renderer.getOptional(WorldRenderer.AMBIENT_LIGHT).orElse(null),
            renderer == null ? null : renderer.getOptional(WorldRenderer.FOG_COLOR).orElse(null),
            renderer == null ? null : renderer.getOptional(WorldRenderer.GRASS_COLOR).orElse(null),
            renderer == null ? null : renderer.getOptional(WorldRenderer.FOLIAGE_COLOR).orElse(null),
            renderer == null ? null : renderer.getOptional(WorldRenderer.WATER_COLOR).orElse(null),
            renderer == null ? null : renderer.getOptional(WorldRenderer.WATER_FOG_COLOR).orElse(null),
            renderer == null ? null : renderer.getOptional(WorldRenderer.PARTICLE).orElse(null),
            renderer == null ? null : renderer.getOptional(WorldRenderer.PARTICLE_PROBABILITY).orElse(null),
            renderer == null ? null : renderer.getOptional(WorldRenderer.TIME).orElse(null),
            renderer == null ? null : renderer.getOptional(WorldRenderer.EFFECTS).orElse(null),
            fogStart,
            fogEnd
        );
        return visuals.isEmpty() ? null : visuals;
    }

    @Nullable
    private static Theme resolveTheme(Vault vault, WorldManager worldManager) {
        Version version = vault.getOptional(Vault.VERSION).orElse(null);
        if (version == null) {
            return null;
        }
        return worldManager.getOptional(WorldManager.THEME)
            .map(VaultRegistry.THEME::getKey)
            .filter(ThemeKey.class::isInstance)
            .map(key -> ((ThemeKey) key).get(version))
            .orElse(null);
    }

    @Nullable
    private static Float invokeOptionalFloat(@Nullable Theme theme, @Nullable Method getter) {
        if (theme == null || getter == null) {
            return null;
        }
        try {
            Object result = getter.invoke(theme);
            if (result instanceof Optional<?> optional && optional.orElse(null) instanceof Float value) {
                return value;
            }
            return null;
        }
        catch (ReflectiveOperationException exception) {
            return null;
        }
    }

    @Nullable
    private static Method findOptionalThemeMethod(String name) {
        try {
            return Theme.class.getMethod(name);
        }
        catch (NoSuchMethodException exception) {
            return null;
        }
    }

    @Nullable
    static Opening getEntranceOpening(PortalData entrance) {
        BlockPos min = entrance.get(PortalData.MIN);
        BlockPos max = entrance.get(PortalData.MAX);
        boolean isThinAlongX = getThickness(min, max, Direction.Axis.X) == 1;
        boolean isThinAlongZ = getThickness(min, max, Direction.Axis.Z) == 1;
        if (isThinAlongX == isThinAlongZ || getThickness(min, max, Direction.Axis.Y) < 2) {
            return null;
        }
        return new Opening(min, max, isThinAlongZ ? Direction.Axis.Z : Direction.Axis.X);
    }

    @Nullable
    static Direction getArrivalDirection(ServerLevel world, Opening entrance, Direction vaultFacing) {
        BlockPos bottom = getBottomCentreBlock(entrance);
        Direction positive = Direction.fromAxisAndDirection(entrance.normalAxis(), Direction.AxisDirection.POSITIVE);
        return VaultPortalGeometry.getArrivalDirection(vaultFacing, entrance.normalAxis(),
            isWalkable(world, bottom.relative(positive)), isWalkable(world, bottom.relative(positive.getOpposite())));
    }

    @Nullable
    static Opening getFrameOpening(ServerLevel hub, BlockPos touchedBlock, UUID vaultId, BlockState frameState) {
        return getOpening(touchedBlock, frameState, pos -> isFrameOf(hub, pos, vaultId));
    }

    @Nullable
    static Opening getLitFrameOpening(ServerLevel hub, BlockPos portalBlock, BlockState frameState) {
        return getOpening(portalBlock, frameState, pos -> hub.getBlockState(pos).getBlock() instanceof VaultPortalBlock);
    }

    static Direction getSideOf(Opening opening, Vec3 position) {
        double plane = opening.bottomCentre().get(opening.normalAxis());
        Direction.AxisDirection axisDirection = position.get(opening.normalAxis()) >= plane
            ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE;
        return Direction.fromAxisAndDirection(opening.normalAxis(), axisDirection);
    }

    static BlockPos getBottomCentreBlock(Opening opening) {
        Vec3 bottomCentre = opening.bottomCentre();
        return new BlockPos(Math.floor(bottomCentre.x), opening.min().getY(), Math.floor(bottomCentre.z));
    }

    @Nullable
    private static Opening getOpening(BlockPos touchedBlock, BlockState frameState, Predicate<BlockPos> isPartOfFrame) {
        Direction.Axis widthAxis = frameState.getValue(NetherPortalBlock.AXIS);
        Direction.Axis normalAxis = widthAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        Set<BlockPos> blocks = collectFrameBlocks(touchedBlock, isPartOfFrame);
        if (blocks == null) {
            return null;
        }
        BlockPos min = blocks.stream().reduce(touchedBlock, VaultFrameBlocks::minCorner);
        BlockPos max = blocks.stream().reduce(touchedBlock, VaultFrameBlocks::maxCorner);
        long boxVolume = (long) (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
        if (getThickness(min, max, normalAxis) != 1 || boxVolume != blocks.size()) {
            return null;
        }
        return new Opening(min, max, normalAxis);
    }

    @Nullable
    private static Set<BlockPos> collectFrameBlocks(BlockPos start, Predicate<BlockPos> isPartOfFrame) {
        Set<BlockPos> found = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start.immutable());
        found.add(start.immutable());
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (!found.contains(next) && isPartOfFrame.test(next)) {
                    if (found.size() >= MAX_FRAME_BLOCKS) {
                        return null;
                    }
                    found.add(next);
                    queue.add(next);
                }
            }
        }
        return found;
    }

    private static boolean isWalkable(ServerLevel world, BlockPos feet) {
        return isFree(world, feet) && isFree(world, feet.above());
    }

    private static boolean isFree(ServerLevel world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty();
    }

    private static int getThickness(BlockPos min, BlockPos max, Direction.Axis axis) {
        return max.get(axis) - min.get(axis) + 1;
    }

    private static BlockPos minCorner(BlockPos a, BlockPos b) {
        return new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
    }

    private static BlockPos maxCorner(BlockPos a, BlockPos b) {
        return new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
    }
}
