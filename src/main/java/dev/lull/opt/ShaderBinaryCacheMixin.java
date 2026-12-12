package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.shaders.ProgramManager;
import com.mojang.blaze3d.shaders.Shader;
import dev.lull.optsupport.ShaderBinaryCache;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Linked shaders are kept on disk and loaded back at the next start or reload instead of being linked again: shorter
 * loading on graphics drivers that do not cache them themselves, the same shader programs. Shaders of other mods' own
 * classes (a shader pack's) are left alone.
 */
@Mixin(ProgramManager.class)
public abstract class ShaderBinaryCacheMixin {
    @WrapOperation(method = "linkShader", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;glLinkProgram(I)V"))
    private static void sleep$cached(int program, Operation<Void> original, Shader shader) {
        ShaderBinaryCache.link(program, shader.getClass() == ShaderInstance.class, id -> original.call(id));
    }
}
