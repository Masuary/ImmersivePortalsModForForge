package qouteall.imm_ptl.core.compat.mixin;

import me.jellysquid.mods.sodium.client.world.WorldSlice;
import me.jellysquid.mods.sodium.client.world.cloned.ChunkRenderContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.render.BiomeTintContext;

@Mixin(value = WorldSlice.class, remap = false)
public class MixinSodiumWorldSlice {
    @Shadow
    @Final
    private Level world;

    @Inject(method = "copyData", at = @At("HEAD"), remap = false)
    private void onCopyData(ChunkRenderContext context, CallbackInfo ci) {
        BiomeTintContext.clear();
    }

    @Inject(
        method = "getBlockTint(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/ColorResolver;)I",
        at = @At("HEAD"),
        remap = true
    )
    private void onGetBlockTintHead(
        BlockPos pos,
        ColorResolver colorResolver,
        CallbackInfoReturnable<Integer> cir
    ) {
        BiomeTintContext.push(world);
    }

    @Inject(
        method = "getBlockTint(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/ColorResolver;)I",
        at = @At("RETURN"),
        remap = true
    )
    private void onGetBlockTintReturn(
        BlockPos pos,
        ColorResolver colorResolver,
        CallbackInfoReturnable<Integer> cir
    ) {
        BiomeTintContext.pop(world);
    }
}
