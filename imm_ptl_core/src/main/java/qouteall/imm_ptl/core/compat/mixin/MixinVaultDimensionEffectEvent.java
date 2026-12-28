package qouteall.imm_ptl.core.compat.mixin;

import iskallia.vault.core.event.client.DimensionEffectEvent;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.compat.vault_hunters.VaultPreviewAtmosphere;

@Mixin(value = DimensionEffectEvent.class, remap = false)
public class MixinVaultDimensionEffectEvent {
    @Inject(
        method = "invoke(Lnet/minecraft/client/renderer/DimensionSpecialEffects;)Liskallia/vault/core/event/client/DimensionEffectEvent$Data;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onInvoke(
        DimensionSpecialEffects effects,
        CallbackInfoReturnable<DimensionEffectEvent.Data> cir
    ) {
        DimensionEffectEvent.Data scoped = VaultPreviewAtmosphere.resolveScopedWorldEffect(effects);
        if (scoped != null) {
            cir.setReturnValue(scoped);
        }
    }
}
