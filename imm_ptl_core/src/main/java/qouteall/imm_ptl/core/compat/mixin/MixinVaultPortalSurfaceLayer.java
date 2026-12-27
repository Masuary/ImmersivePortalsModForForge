package qouteall.imm_ptl.core.compat.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;

@Pseudo
@Mixin(targets = "iskallia.vault.client.render.portal.VaultPortalSurfaceLayer", remap = false)
public class MixinVaultPortalSurfaceLayer {

    @Inject(
        method = "m_5744_(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/Camera;F)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void ip_skipModernSurfaceLayerInsidePortal(
        VertexConsumer consumer, Camera camera, float partialTick, CallbackInfo ci
    ) {
        if (PortalRendering.isRendering()) {
            ci.cancel();
        }
    }
}
