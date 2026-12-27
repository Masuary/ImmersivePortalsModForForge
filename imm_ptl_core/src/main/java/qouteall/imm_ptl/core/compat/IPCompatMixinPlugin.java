package qouteall.imm_ptl.core.compat;

import net.minecraftforge.fml.loading.LoadingModList;
import net.minecraftforge.fml.loading.moddiscovery.ModFileInfo;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.nio.file.Files;
import java.util.List;
import java.util.Set;

public class IPCompatMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
    
    }
    
    @Override
    public String getRefMapperConfig() {
        return null;
    }
    
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        
        
        if (mixinClassName.contains("IrisSodium")) {
            boolean sodiumLoaded = LoadingModList.get().getModFileById("rubidium") != null;
            boolean irisLoaded = LoadingModList.get().getModFileById("oculus") != null;
            return sodiumLoaded && irisLoaded;
        }
        
        if (mixinClassName.contains("Iris")) {
            boolean irisLoaded = LoadingModList.get().getModFileById("oculus") != null;
            return irisLoaded;
        }
        
        if (mixinClassName.contains("Sodium")) {
            boolean sodiumLoaded = LoadingModList.get().getModFileById("rubidium") != null;
            return sodiumLoaded;
        }
        
        if (mixinClassName.contains("Flywheel")) {
            boolean flywheelLoaded = LoadingModList.get().getModFileById("flywheel") != null;
            return flywheelLoaded;
        }

        if (mixinClassName.endsWith("MixinVaultPortalExtent")) {
            ModFileInfo vaultMod = LoadingModList.get().getModFileById("the_vault");
            return vaultMod != null
                && Files.exists(vaultMod.getFile().findResource("iskallia/vault/client/render/portal/VaultPortalExtent.class"));
        }

        if (mixinClassName.endsWith("MixinVaultPortalSurfaceLayer")) {
            ModFileInfo vaultMod = LoadingModList.get().getModFileById("the_vault");
            return vaultMod != null
                && Files.exists(vaultMod.getFile().findResource("iskallia/vault/client/render/portal/VaultPortalSurfaceLayer.class"));
        }

        if (mixinClassName.contains("Vault")) {
            return LoadingModList.get().getModFileById("the_vault") != null;
        }

        if (mixinClassName.contains("Lucent")) {
            boolean lucentLoaded = LoadingModList.get().getModFileById("lucent") != null;
            return lucentLoaded;
        }
        
        return false;
    }
    
    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    
    }
    
    @Override
    public List<String> getMixins() {
        return null;
    }
    
    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    
    }
    
    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    
    }

}
