package qouteall.imm_ptl.core.compat.mixin;

import iskallia.vault.core.event.client.BiomeColorsEvent;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.compat.vault_hunters.VaultPreviewAtmosphere;

@Mixin(value = BiomeColorsEvent.class, remap = false)
public class MixinVaultBiomeColorsEvent {
    @Inject(
        method = "invoke(Lnet/minecraft/world/level/biome/Biome;DDILiskallia/vault/core/event/client/BiomeColorsEvent$Type;)Liskallia/vault/core/event/client/BiomeColorsEvent$Data;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onInvoke(
        Biome biome,
        double posX,
        double posZ,
        int color,
        BiomeColorsEvent.Type type,
        CallbackInfoReturnable<BiomeColorsEvent.Data> cir
    ) {
        BiomeColorsEvent.Data scoped = VaultPreviewAtmosphere.resolveScopedBiomeColor(
            biome, posX, posZ, color, type
        );
        if (scoped != null) {
            cir.setReturnValue(scoped);
        }
    }
}
