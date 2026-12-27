package qouteall.imm_ptl.core.compat.vault_hunters;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

public record VaultThemeVisuals(
    @Nullable Float ambientLight,
    @Nullable Integer fogColor,
    @Nullable Integer grassColor,
    @Nullable Integer foliageColor,
    @Nullable Integer waterColor,
    @Nullable Integer waterFogColor,
    @Nullable String particle,
    @Nullable Float particleProbability,
    @Nullable Integer time,
    @Nullable ResourceLocation effects,
    @Nullable Float fogStart,
    @Nullable Float fogEnd
) {
    private static final String NBT_AMBIENT_LIGHT = "ambientLight";
    private static final String NBT_FOG_COLOR = "fogColor";
    private static final String NBT_GRASS_COLOR = "grassColor";
    private static final String NBT_FOLIAGE_COLOR = "foliageColor";
    private static final String NBT_WATER_COLOR = "waterColor";
    private static final String NBT_WATER_FOG_COLOR = "waterFogColor";
    private static final String NBT_PARTICLE = "particle";
    private static final String NBT_PARTICLE_PROBABILITY = "particleProbability";
    private static final String NBT_TIME = "time";
    private static final String NBT_EFFECTS = "effects";
    private static final String NBT_FOG_START = "fogStart";
    private static final String NBT_FOG_END = "fogEnd";

    public boolean isEmpty() {
        return ambientLight == null
            && fogColor == null
            && grassColor == null
            && foliageColor == null
            && waterColor == null
            && waterFogColor == null
            && particle == null
            && particleProbability == null
            && time == null
            && effects == null
            && fogStart == null
            && fogEnd == null;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        if (ambientLight != null) {
            tag.putFloat(NBT_AMBIENT_LIGHT, ambientLight);
        }
        if (fogColor != null) {
            tag.putInt(NBT_FOG_COLOR, fogColor);
        }
        if (grassColor != null) {
            tag.putInt(NBT_GRASS_COLOR, grassColor);
        }
        if (foliageColor != null) {
            tag.putInt(NBT_FOLIAGE_COLOR, foliageColor);
        }
        if (waterColor != null) {
            tag.putInt(NBT_WATER_COLOR, waterColor);
        }
        if (waterFogColor != null) {
            tag.putInt(NBT_WATER_FOG_COLOR, waterFogColor);
        }
        if (particle != null) {
            tag.putString(NBT_PARTICLE, particle);
        }
        if (particleProbability != null) {
            tag.putFloat(NBT_PARTICLE_PROBABILITY, particleProbability);
        }
        if (time != null) {
            tag.putInt(NBT_TIME, time);
        }
        if (effects != null) {
            tag.putString(NBT_EFFECTS, effects.toString());
        }
        if (fogStart != null) {
            tag.putFloat(NBT_FOG_START, fogStart);
        }
        if (fogEnd != null) {
            tag.putFloat(NBT_FOG_END, fogEnd);
        }
        return tag;
    }

    @Nullable
    public static VaultThemeVisuals fromTag(CompoundTag tag) {
        if (tag.isEmpty()) {
            return null;
        }
        VaultThemeVisuals visuals = new VaultThemeVisuals(
            tag.contains(NBT_AMBIENT_LIGHT) ? tag.getFloat(NBT_AMBIENT_LIGHT) : null,
            tag.contains(NBT_FOG_COLOR) ? tag.getInt(NBT_FOG_COLOR) : null,
            tag.contains(NBT_GRASS_COLOR) ? tag.getInt(NBT_GRASS_COLOR) : null,
            tag.contains(NBT_FOLIAGE_COLOR) ? tag.getInt(NBT_FOLIAGE_COLOR) : null,
            tag.contains(NBT_WATER_COLOR) ? tag.getInt(NBT_WATER_COLOR) : null,
            tag.contains(NBT_WATER_FOG_COLOR) ? tag.getInt(NBT_WATER_FOG_COLOR) : null,
            tag.contains(NBT_PARTICLE) ? tag.getString(NBT_PARTICLE) : null,
            tag.contains(NBT_PARTICLE_PROBABILITY) ? tag.getFloat(NBT_PARTICLE_PROBABILITY) : null,
            tag.contains(NBT_TIME) ? tag.getInt(NBT_TIME) : null,
            tag.contains(NBT_EFFECTS) ? ResourceLocation.tryParse(tag.getString(NBT_EFFECTS)) : null,
            tag.contains(NBT_FOG_START) ? tag.getFloat(NBT_FOG_START) : null,
            tag.contains(NBT_FOG_END) ? tag.getFloat(NBT_FOG_END) : null
        );
        return visuals.isEmpty() ? null : visuals;
    }

    public static float computeBrightness(float ambientLight, int lightLevel) {
        int clamped = Math.max(0, Math.min(15, lightLevel));
        float f = clamped / 15.0F;
        float f1 = f / (4.0F - 3.0F * f);
        return f1 + ambientLight * (1.0F - f1);
    }

    public static int computeShaderSkyLight(float ambientLight, int blockLight) {
        float clampedAmbient = Math.max(0.0F, Math.min(1.0F, ambientLight));
        float brightness = computeBrightness(clampedAmbient, blockLight);
        int level = Math.round((float) Math.pow(Math.max(0.0F, Math.min(1.0F, brightness)), 0.4) * 14.0F);
        return Math.max(0, Math.min(14, level));
    }
}
