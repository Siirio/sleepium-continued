package me.jellysquid.mods.sodium.mixin.extras.culling;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.fml.loading.LoadingModList;
import org.embeddedt.embeddium.extras.EmbyConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A sound farther away than it can be heard is not started. Sounds with a distance delay (thunder) are left alone, and
 * nothing is skipped with Valkyrien Skies. (The rule of Flerovium by MoePus, LGPL-3.0.)
 */
@Mixin(ClientLevel.class)
public class SoundDistanceMixin {
    @Inject(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V", at = @At("HEAD"), cancellable = true)
    private void embeddium$skipUnheard(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch,
                                       boolean distanceDelay, long seed, CallbackInfo ci) {
        if (distanceDelay || !EmbyConfig.farSoundCullingCache || LoadingModList.get().getModFileById("valkyrienskies") != null) {
            return;
        }

        double range = sound.getRange(volume);

        if (Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(x, y, z) > range * range + 1.0) {
            ci.cancel();
        }
    }
}
