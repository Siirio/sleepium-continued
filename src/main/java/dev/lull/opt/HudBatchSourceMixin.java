package dev.lull.opt;

import com.mojang.blaze3d.vertex.BufferBuilder;
import dev.lull.merged.hudbatch.SourceAccess;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(MultiBufferSource.BufferSource.class)
public abstract class HudBatchSourceMixin implements SourceAccess {
    @Shadow @Final protected Map<RenderType, BufferBuilder> fixedBuffers;

    @Override
    public Map<RenderType, BufferBuilder> sleep$fixedBuffers() {
        return fixedBuffers;
    }
}
