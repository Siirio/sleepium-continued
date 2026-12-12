package dev.lull.opt;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.lull.merged.particlecore.ParticleLimits;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ParticleCoreRenderMixin's potion swirls: the owners named in the setting get none. */
@Mixin(LivingEntity.class)
public abstract class ParticleCorePotionMixin {
    @WrapWithCondition(method = "tickEffects", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private boolean sleep$swirl(Level level, ParticleOptions options, double x, double y, double z, double r, double g, double b) {
        if (!level.isClientSide) return true;
        Object owner = this;
        if (owner instanceof Player player) return !ParticleLimits.noSwirls(player.isLocalPlayer() ? "self" : "others");
        return !(owner instanceof Mob && ParticleLimits.noSwirls("mobs"));
    }
}
