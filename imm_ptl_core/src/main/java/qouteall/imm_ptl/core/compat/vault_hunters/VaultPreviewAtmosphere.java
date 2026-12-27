package qouteall.imm_ptl.core.compat.vault_hunters;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import iskallia.vault.core.event.ClientEvents;
import iskallia.vault.core.event.client.AmbientLightEvent;
import iskallia.vault.core.event.client.AmbientParticlesEvent;
import iskallia.vault.core.event.client.BiomeColorsEvent;
import iskallia.vault.core.event.client.DimensionEffectEvent;
import iskallia.vault.core.vault.ClientVaults;
import iskallia.vault.core.vault.Vault;
import iskallia.vault.core.vault.WorldManager;
import iskallia.vault.mixin.AccessorDimensionSpecialEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.AmbientParticleSettings;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.compat.vault_hunters.VaultRules.VaultPortalRole;
import qouteall.imm_ptl.core.platform_specific.forge.networking.Spawn_Entity;
import qouteall.imm_ptl.core.portal.Portal;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@OnlyIn(Dist.CLIENT)
public final class VaultPreviewAtmosphere {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Object EVENT_OWNER = new Object();
    private static final Map<ResourceKey<Level>, VaultThemeVisuals> visualsByDimension = new ConcurrentHashMap<>();
    private static final Map<String, Optional<ParticleOptions>> particleCache = new ConcurrentHashMap<>();
    @Nullable
    private static final Method SCALE_THEME_PARTICLE_CHANCE = findParticleDensityScaler();

    private VaultPreviewAtmosphere() {
    }

    public static void init() {
        Spawn_Entity.clientPortalSpawnSignal.connect(VaultPreviewAtmosphere::onPortalSpawn);
        ClientWorldLoader.clientDimensionDynamicRemoveSignal.connect(visualsByDimension::remove);
        IPGlobal.clientCleanupSignal.connect(() -> {
            visualsByDimension.clear();
            particleCache.clear();
        });
        ClientEvents.AMBIENT_LIGHT.register(EVENT_OWNER, VaultPreviewAtmosphere::onAmbientLight);
        ClientEvents.BIOME_COLORS.register(EVENT_OWNER, VaultPreviewAtmosphere::onBiomeColors);
        ClientEvents.AMBIENT_PARTICLE.register(EVENT_OWNER, VaultPreviewAtmosphere::onAmbientParticle);
        ClientEvents.WORLD_EFFECT.register(EVENT_OWNER, VaultPreviewAtmosphere::onWorldEffect);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, VaultPreviewAtmosphere::onRenderFog);
        MinecraftForge.EVENT_BUS.addListener(VaultPreviewAtmosphere::onClientTick);
    }

    private static void onPortalSpawn(Portal portal) {
        if (!(portal instanceof VaultPortal vaultPortal) || vaultPortal.getRole() != VaultPortalRole.ENTRY) {
            return;
        }
        VaultThemeVisuals visuals = vaultPortal.getThemeVisuals();
        if (visuals == null || vaultPortal.dimensionTo == null) {
            return;
        }
        visualsByDimension.put(vaultPortal.dimensionTo, visuals);
        if (visuals.time() != null && !isActiveClientVault(vaultPortal.dimensionTo.location())) {
            ClientLevel world = ClientWorldLoader.getOptionalWorld(vaultPortal.dimensionTo);
            if (world != null) {
                world.setDayTime(visuals.time());
            }
        }
    }

    @Nullable
    private static VaultThemeVisuals getPreviewVisuals(@Nullable Level level) {
        Level target = level != null ? level : Minecraft.getInstance().level;
        if (!(target instanceof ClientLevel clientLevel)) {
            return null;
        }
        ResourceKey<Level> dimension = clientLevel.dimension();
        VaultThemeVisuals visuals = visualsByDimension.get(dimension);
        if (visuals == null || isActiveClientVault(dimension.location())) {
            return null;
        }
        return visuals;
    }

    private static boolean isActiveClientVault(ResourceLocation dimensionId) {
        return ClientVaults.getActive()
            .flatMap(vault -> vault.getOptional(Vault.WORLD))
            .flatMap(worldManager -> worldManager.getOptional(WorldManager.KEY))
            .map(dimensionId::equals)
            .orElse(false);
    }

    private static void onAmbientLight(AmbientLightEvent.Data data) {
        Level level = data.getWorld() instanceof Level world ? world : Minecraft.getInstance().level;
        VaultThemeVisuals visuals = getPreviewVisuals(level);
        if (visuals != null && visuals.ambientLight() != null) {
            data.setBrightness(VaultThemeVisuals.computeBrightness(visuals.ambientLight(), data.getLightLevel()));
        }
    }

    private static void onBiomeColors(BiomeColorsEvent.Data data) {
        VaultThemeVisuals visuals = getPreviewVisuals(null);
        if (visuals == null) {
            return;
        }
        Integer color = switch (data.getType()) {
            case FOG -> visuals.fogColor();
            case GRASS -> visuals.grassColor();
            case FOLIAGE -> visuals.foliageColor();
            case WATER -> visuals.waterColor();
            case WATER_FOG -> visuals.waterFogColor();
        };
        if (color != null) {
            data.setColor(color);
        }
    }

    private static void onAmbientParticle(AmbientParticlesEvent.Data data) {
        VaultThemeVisuals visuals = getPreviewVisuals(null);
        if (visuals == null || visuals.particle() == null || visuals.particleProbability() == null) {
            return;
        }
        float chance = scaleParticleChance(visuals.particleProbability());
        if (chance <= 0.0F) {
            data.setSettings(null);
            return;
        }
        ParticleOptions options = parseParticle(visuals.particle());
        data.setSettings(options == null ? null : new AmbientParticleSettings(options, chance));
    }

    private static void onWorldEffect(DimensionEffectEvent.Data data) {
        VaultThemeVisuals visuals = getPreviewVisuals(null);
        if (visuals == null || visuals.effects() == null) {
            return;
        }
        DimensionSpecialEffects effects = AccessorDimensionSpecialEffects.getEffects().get(visuals.effects());
        if (effects != null) {
            data.setEffects(effects);
        }
    }

    private static void onRenderFog(EntityViewRenderEvent.RenderFogEvent event) {
        if (event.isCanceled()
            || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN
            || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        VaultThemeVisuals visuals = getPreviewVisuals(null);
        if (visuals == null || (visuals.fogStart() == null && visuals.fogEnd() == null)) {
            return;
        }
        float fogStart = visuals.fogStart() != null ? visuals.fogStart() : event.getNearPlaneDistance();
        float fogEnd = visuals.fogEnd() != null ? visuals.fogEnd() : event.getFarPlaneDistance();
        event.setNearPlaneDistance(fogStart);
        event.setFarPlaneDistance(fogEnd);
        event.setCanceled(true);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || visualsByDimension.isEmpty()) {
            return;
        }
        for (Map.Entry<ResourceKey<Level>, VaultThemeVisuals> entry : visualsByDimension.entrySet()) {
            VaultThemeVisuals visuals = entry.getValue();
            if (visuals.time() == null || isActiveClientVault(entry.getKey().location())) {
                continue;
            }
            ClientLevel world = ClientWorldLoader.getOptionalWorld(entry.getKey());
            if (world != null) {
                world.setDayTime(visuals.time());
            }
        }
    }

    @Nullable
    private static ParticleOptions parseParticle(String rawParticle) {
        return particleCache.computeIfAbsent(rawParticle, VaultPreviewAtmosphere::readParticle).orElse(null);
    }

    private static Optional<ParticleOptions> readParticle(String rawParticle) {
        try {
            StringReader reader = new StringReader(rawParticle);
            ResourceLocation particleId = ResourceLocation.read(reader);
            ParticleType<?> type = ForgeRegistries.PARTICLE_TYPES.getValue(particleId);
            if (type == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(deserializeParticle(reader, type));
        }
        catch (CommandSyntaxException exception) {
            LOGGER.warn("Could not parse vault preview particle '{}': {}", rawParticle, exception.getMessage());
            return Optional.empty();
        }
    }

    private static <T extends ParticleOptions> T deserializeParticle(StringReader reader, ParticleType<T> type)
        throws CommandSyntaxException {
        return type.getDeserializer().fromCommand(type, reader);
    }

    private static float scaleParticleChance(float probability) {
        if (SCALE_THEME_PARTICLE_CHANCE == null) {
            return probability;
        }
        try {
            Object result = SCALE_THEME_PARTICLE_CHANCE.invoke(null, probability);
            return result instanceof Float scaled ? scaled : probability;
        }
        catch (ReflectiveOperationException exception) {
            return probability;
        }
    }

    @Nullable
    private static Method findParticleDensityScaler() {
        try {
            Class<?> densityClass = Class.forName(
                "iskallia.vault.client.particles.VaultParticleDensity",
                false,
                VaultPreviewAtmosphere.class.getClassLoader()
            );
            return densityClass.getMethod("scaleThemeParticleChance", float.class);
        }
        catch (ReflectiveOperationException exception) {
            return null;
        }
    }
}
