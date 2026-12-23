package dev.lull.optsupport;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * A biome tag named by a config string (CitadelBiomeTagMixin). Comparing every tag's location.toString() with the string
 * is true for exactly one tag, and only when the string is itself such a toString ("namespace:path"); otherwise no key.
 */
public record BiomeTagValue(String value, TagKey<Biome> key) {
    public static BiomeTagValue of(String value) {
        ResourceLocation id = canonical(value);
        return new BiomeTagValue(value, id != null ? TagKey.create(Registries.BIOME, id) : null);
    }

    /** the location whose toString() is the value, or null */
    public static ResourceLocation canonical(String value) {
        ResourceLocation id = value == null ? null : ResourceLocation.tryParse(value);
        return id != null && id.toString().equals(value) ? id : null;
    }
}
