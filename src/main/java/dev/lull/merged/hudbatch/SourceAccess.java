package dev.lull.merged.hudbatch;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;

/** put on BufferSource by HudBatchSourceMixin */
public interface SourceAccess {
    Map<RenderType, BufferBuilder> sleep$fixedBuffers();
}
