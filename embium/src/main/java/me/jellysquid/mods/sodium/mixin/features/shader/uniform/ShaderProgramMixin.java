package me.jellysquid.mods.sodium.mixin.features.shader.uniform;

import com.mojang.blaze3d.shaders.Uniform;
import me.jellysquid.mods.sodium.client.gl.shader.uniform.UniformSnapshot;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import org.spongepowered.asm.mixin.Final;
import org.embeddedt.embeddium.render.SleepiumTakeovers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.renderer.ShaderInstance;

/**
 * On the NVIDIA drivers (and maybe some others), the OpenGL submission thread requires expensive state synchronization
 * to happen when glGetUniformLocation and glGetInteger are called. In our case, this is rather unnecessary, since
 * these uniform locations can be trivially cached.
 */
@Mixin(ShaderInstance.class)
public class ShaderProgramMixin {
    @Unique
    private static final boolean SLEEPIUM_SAMPLERS = SleepiumTakeovers.takes("samplercache");
    @Unique
    private static final boolean SLEEPIUM_UNIFORMS = SleepiumTakeovers.takes("uniformskip");

    @Shadow
    @Final
    private List<String> samplerNames;

    @Shadow
    @Final
    private List<Integer> samplerLocations;

    @Shadow
    @Final
    private int programId;

    @Shadow
    @Final
    private List<Uniform> uniforms;
    @Unique
    private Object2IntMap<String> uniformCache;

    @Redirect(method = "apply", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/shaders/Uniform;glGetUniformLocation(ILjava/lang/CharSequence;)I"))
    private int redirectGetUniformLocation(int program, CharSequence name) {
        if (SLEEPIUM_SAMPLERS) {
            // the locations the program already looked up; anything else is asked from the driver, as vanilla does
            for (int i = 0, n = Math.min(this.samplerNames.size(), this.samplerLocations.size()); i < n; i++) {
                if (this.samplerNames.get(i) == name) return this.samplerLocations.get(i);
            }
            return Uniform.glGetUniformLocation(program, name);
        }

        if(this.uniformCache == null) {
            this.uniformCache = new Object2IntOpenHashMap<>();
            this.uniformCache.defaultReturnValue(-1);

            for (var samplerName : this.samplerNames) {
                var location = Uniform.glGetUniformLocation(this.programId, samplerName);

                if(location != -1)
                    this.uniformCache.put(samplerName, location);
            }
        }
        var location = this.uniformCache.getInt(name);

        if (location == -1) {
            throw new IllegalStateException("Failed to find uniform '%s' during shader bind".formatted(name));
        }

        return location;
    }

    @Redirect(method = "apply", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/ShaderInstance;uniforms:Ljava/util/List;", ordinal = 0))
    private List<Uniform> uploadUniforms(ShaderInstance instance) {
        List<Uniform> uniforms = this.uniforms;
        // Sleepium compares values itself when it has the job (and UniformMixin is then left out)
        boolean skipUnchanged = !SLEEPIUM_UNIFORMS && instance.getClass() == ShaderInstance.class;
        //noinspection ForLoopReplaceableByForEach
        for(int i = 0; i < uniforms.size(); i++) {
            Uniform uniform = uniforms.get(i);

            if (skipUnchanged && ((UniformSnapshot) uniform).sodium$matchesLastUpload()) {
                continue;
            }

            uniform.upload();
        }
        return Collections.emptyList();
    }
}
