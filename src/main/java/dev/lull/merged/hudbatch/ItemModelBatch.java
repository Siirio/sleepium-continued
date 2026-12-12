package dev.lull.merged.hudbatch;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import org.joml.Vector3f;

/**
 * The item models of one batch: items lit differently (flat and block items) keep their own layer, each setting its
 * lights when drawn. From ImmediatelyFast (RaphiMC, LGPL-3.0-or-later): ItemModelBatchingBuffer.
 */
public final class ItemModelBatch extends HudBatch {
    private record Lights(Vector3f first, Vector3f second) {
        static Lights now() {
            return new Lights(new Vector3f(RenderSystem.shaderLightDirections[0]), new Vector3f(RenderSystem.shaderLightDirections[1]));
        }

        void apply() {
            RenderSystem.setShaderLights(first, second);
        }
    }

    private record Key(RenderType type, Lights lights) {}

    private static final class Lit extends RenderType {
        private static Lights before;

        Lit(RenderType type, Lights lights) {
            super(type.name, type.format(), type.mode(), type.bufferSize(), type.affectsCrumbling(), type.sortOnUpload, () -> {
                type.setupRenderState();
                before = Lights.now();
                lights.apply();
            }, () -> {
                type.clearRenderState();
                before.apply();
            });
        }
    }

    private final Map<Key, RenderType> layers = new Object2ObjectOpenHashMap<>();
    private final Map<RenderType, Set<RenderType>> byType = new Object2ObjectOpenHashMap<>();

    private ItemModelBatch(Map<RenderType, BufferBuilder> glint) {
        super(glint);
    }

    /** the glint layers keep their own builders, as in the game's source: they are drawn after the items */
    static ItemModelBatch create() {
        Map<RenderType, BufferBuilder> glint = new LinkedHashMap<>();
        var source = (SourceAccess) Minecraft.getInstance().renderBuffers().bufferSource();
        for (RenderType type : source.sleep$fixedBuffers().keySet()) {
            if (type.name.contains("glint")) glint.put(type, new BufferBuilder(type.bufferSize()));
        }
        return new ItemModelBatch(glint);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        if (fixedBuffers.containsKey(type)) return super.getBuffer(type);
        RenderType lit = layers.computeIfAbsent(new Key(type, Lights.now()), k -> new Lit(k.type(), k.lights()));
        byType.computeIfAbsent(type, k -> new HashSet<>()).add(lit);
        return super.getBuffer(lit);
    }

    @Override
    public void endBatch(RenderType type) {
        Set<RenderType> lit = byType.remove(type);
        if (lit == null) super.endBatch(type);
        else for (RenderType one : lit) super.endBatch(one);
    }

    @Override
    public void endBatch() {
        RenderSystem.enableBlend();
        super.endBatch();
        RenderSystem.disableBlend();
        layers.clear();
        byType.clear();
    }

    @Override
    public void discard() {
        super.discard();
        layers.clear();
        byType.clear();
    }
}
