package qouteall.imm_ptl.core.compat.vault_hunters;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import qouteall.imm_ptl.core.compat.vault_hunters.VaultRules.VaultPortalRole;
import qouteall.imm_ptl.core.platform_specific.IPRegistry;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalExtension;
import qouteall.q_misc_util.Helper;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A see-through portal laid over a Vault Hunters portal: a hub frame (ENTRY, into the vault's start room) or the
 * start-room portal (EXIT, back to the frame). Every crossing is decided by Vault Hunters' own logic for that portal
 * block (join checks, bail and exit objectives); this class holds no Vault Hunters types, so the entity type can be
 * registered without Vault Hunters, and all decisions are made in {@link VaultPortalLinks}.
 */
public class VaultPortal extends Portal {
    private static final int VALIDATION_INTERVAL_TICKS = 20;
    private static final String NBT_ROLE = "vaultPortalRole";
    private static final String NBT_VAULT_ID = "vaultId";
    private static final String NBT_VH_BLOCK = "vaultHuntersBlock";
    private static final String NBT_THEME_VISUALS = "vaultThemeVisuals";

    private VaultPortalRole role = VaultPortalRole.ENTRY;
    private UUID vaultId;
    // the Vault Hunters portal block whose own logic runs for each crossing
    private BlockPos vaultHuntersBlock;
    @Nullable
    private VaultThemeVisuals themeVisuals;

    public VaultPortal(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    public static VaultPortal create(
        ServerLevel level, VaultPortalRole role, UUID vaultId, BlockPos vaultHuntersBlock,
        VaultPortalGeometry.Placement placement, ResourceKey<Level> destinationDimension,
        @Nullable VaultThemeVisuals themeVisuals
    ) {
        VaultPortal portal = IPRegistry.VAULT_PORTAL.get().create(level);
        if (portal == null) {
            throw new IllegalStateException("Could not create a vault portal entity in " + level.dimension().location());
        }
        portal.role = role;
        portal.vaultId = vaultId;
        portal.vaultHuntersBlock = vaultHuntersBlock;
        portal.themeVisuals = themeVisuals;
        portal.setOriginPos(placement.origin());
        portal.axisW = placement.axisW();
        portal.axisH = placement.axisH();
        portal.width = placement.width();
        portal.height = placement.height();
        portal.dimensionTo = destinationDimension;
        portal.setDestination(placement.destination());
        portal.setRotationTransformationD(placement.rotation());
        portal.setInteractable(false);
        PortalExtension.get(portal).adjustPositionAfterTeleport = false;
        return portal;
    }

    public VaultPortalRole getRole() {
        return role;
    }

    public UUID getVaultId() {
        return vaultId;
    }

    public BlockPos getVaultHuntersBlock() {
        return vaultHuntersBlock;
    }

    @Nullable
    public VaultThemeVisuals getThemeVisuals() {
        return themeVisuals;
    }

    @Override
    public boolean canTeleportEntity(Entity entity) {
        return super.canTeleportEntity(entity)
            && entity instanceof Player player
            && player.isAlive()
            && !player.isDeadOrDying()
            && !player.isRemoved()
            && !player.isPassenger()
            && VaultRules.mayUseVaultPortal(true, player.isSpectator());
    }

    // whether the box is at this window rather than beside it (see VaultPortalGeometry.isBoxAtWindow)
    public boolean isBoxAtWindow(AABB box, double maxPlaneDistance) {
        return VaultPortalGeometry.isBoxAtWindow(getOriginPos(), axisW, axisH, width, height, box, maxPlaneDistance);
    }

    /**
     * Runs Vault Hunters' own logic for this portal for a player whose client has just crossed it at
     * {@code crossingEyePos}.
     *
     * @return whether the crossing may complete
     */
    public boolean admitCrossingOnServer(ServerPlayer player, Vec3 crossingEyePos) {
        return VaultRules.isVaultHuntersPresent() && VaultPortalLinks.admitCrossing(player, this, crossingEyePos);
    }

    @Override
    public void onEntityTeleportedOnServer(Entity entity) {
        super.onEntityTeleportedOnServer(entity);
        if (entity instanceof ServerPlayer player && VaultRules.isVaultHuntersPresent()) {
            VaultPortalLinks.onCrossed(player, this);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide || isRemoved()) {
            return;
        }
        if (vaultId == null || vaultHuntersBlock == null) {
            Helper.err("Removed a vault portal without its vault data " + this);
            remove(RemovalReason.DISCARDED);
            return;
        }
        if (!VaultRules.isVaultHuntersPresent()) {
            remove(RemovalReason.DISCARDED);
            return;
        }
        if (tickCount == 1 || tickCount % VALIDATION_INTERVAL_TICKS == 0) {
            VaultPortalLinks.removeIfStale(this);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // a portal missing these keys was not made by VaultPortalLinks; it removes itself on its next server tick
        if (tag.contains(NBT_ROLE) && tag.hasUUID(NBT_VAULT_ID) && tag.contains(NBT_VH_BLOCK)) {
            role = VaultPortalRole.valueOf(tag.getString(NBT_ROLE));
            vaultId = tag.getUUID(NBT_VAULT_ID);
            vaultHuntersBlock = NbtUtils.readBlockPos(tag.getCompound(NBT_VH_BLOCK));
            themeVisuals = tag.contains(NBT_THEME_VISUALS)
                ? VaultThemeVisuals.fromTag(tag.getCompound(NBT_THEME_VISUALS))
                : null;
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (vaultId != null && vaultHuntersBlock != null) {
            tag.putString(NBT_ROLE, role.name());
            tag.putUUID(NBT_VAULT_ID, vaultId);
            tag.put(NBT_VH_BLOCK, NbtUtils.writeBlockPos(vaultHuntersBlock));
            if (themeVisuals != null && !themeVisuals.isEmpty()) {
                tag.put(NBT_THEME_VISUALS, themeVisuals.toTag());
            }
        }
    }
}
