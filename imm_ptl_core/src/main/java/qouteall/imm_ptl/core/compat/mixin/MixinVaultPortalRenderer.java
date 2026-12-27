package qouteall.imm_ptl.core.compat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.block.entity.VaultPortalTileEntity;
import iskallia.vault.block.render.VaultPortalRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.compat.vault_hunters.VaultWindowRendering;

@Mixin(value = VaultPortalRenderer.class, remap = false)
public class MixinVaultPortalRenderer {

    @Inject(
        method = "render(Liskallia/vault/block/entity/VaultPortalTileEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void ip_skipWindowedPortalSurface(
        VaultPortalTileEntity tile,
        float partialTick,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int packedLight,
        int packedOverlay,
        CallbackInfo ci
    ) {
        if (tile.getLevel() != null && VaultWindowRendering.isCoveredByWindow(tile.getLevel(), tile.getBlockPos())) {
            ci.cancel();
        }
    }
}
