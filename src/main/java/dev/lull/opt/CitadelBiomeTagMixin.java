package dev.lull.opt;

import dev.lull.optsupport.BiomeTagValue;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * CitadelBiomeTag (-Dlab.opt.CitadelBiomeTagMixin): a Citadel spawn config's BIOME_TAG entry streams every tag of the
 * biome and builds each tag's name string to compare it, at every spawn and worldgen check of the mods using it. A bound
 * registry holder answers the same from its tag set (BiomeTagValue); nothing is cached per biome, so reloads need no
 * invalidation. Other holders, and strings that are no canonical tag name, take Citadel's own lines.
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.citadel.config.biome.SpawnBiomeData$SpawnBiomeEntry", remap = false)
public abstract class CitadelBiomeTagMixin {
    @Shadow
    boolean negate;
    @Shadow
    String value;
    @Unique
    private BiomeTagValue sleep$tag;

    @Inject(method = "matches", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/Holder;getTagKeys()Ljava/util/stream/Stream;"))   // (Forge's own method: no mapping)
    private void sleep$fromTagSet(Holder<Biome> biome, ResourceLocation name, CallbackInfoReturnable<Boolean> cir) {
        if (!(biome instanceof Holder.Reference<Biome> reference)) return;
        BiomeTagValue tag = this.sleep$tag;   // (a record: a racing reader sees it whole or null)
        if (tag == null || tag.value() != this.value) this.sleep$tag = tag = BiomeTagValue.of(this.value);
        if (tag.key() != null) cir.setReturnValue(reference.is(tag.key()) != this.negate);
    }
}
