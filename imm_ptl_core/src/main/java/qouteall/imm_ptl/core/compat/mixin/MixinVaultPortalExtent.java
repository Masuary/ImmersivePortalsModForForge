package qouteall.imm_ptl.core.compat.mixin;

import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;

@Pseudo
@Mixin(targets = "iskallia.vault.client.render.portal.VaultPortalExtent", remap = false)
public class MixinVaultPortalExtent {

    // VaultPortalSurfaceLayer shares one particle instance per ClientLevel; entering it during a portal pass would
    // tear down and recreate that layer on every level swap instead of falling back to Vault Hunters' block model.
    @Inject(method = "usesModernLook", at = @At("HEAD"), cancellable = true)
    private static void ip_skipModernSurfaceInsidePortal(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (PortalRendering.isRendering()) {
            cir.setReturnValue(false);
        }
    }
}
