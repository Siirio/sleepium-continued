package dev.lull.merged.hudbatch;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.resources.ResourceLocation;

/**
 * A buffer source that keeps one builder per render type and draws them together at the end, in an order where text lies
 * over the rest. From ImmediatelyFast (RaphiMC, LGPL-3.0-or-later): BatchableBufferSource and BatchingBuffer.
 */
public class HudBatch extends MultiBufferSource.BufferSource {
    /** true while a batch of ours is being drawn: those draws do not force the other batches out */
    public static boolean drawing;
    private static final BufferBuilder NONE = new BufferBuilder(0);
    private static final List<BufferBuilder> POOL = new ArrayList<>();

    protected final Map<RenderType, Set<BufferBuilder>> extra = new Object2ObjectLinkedOpenHashMap<>();
    protected final Set<RenderType> active = new ObjectLinkedOpenHashSet<>();
    private boolean extraFirst;

    public HudBatch() {
        this(ImmutableMap.of());
    }

    public HudBatch(Map<RenderType, BufferBuilder> fixed) {
        super(NONE, fixed);
    }

    public boolean hasData() {
        return !active.isEmpty();
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        Optional<RenderType> now = type.asOptional();
        if (!extraFirst && !lastState.equals(now) && lastState.isPresent() && !fixedBuffers.containsKey(lastState.get())) extraFirst = true;
        lastState = now;
        BufferBuilder builder = builderFor(type);
        if (builder.building()) {
            if (!type.canConsolidateConsecutiveGeometry()) throw new IllegalStateException("shared vertices into one buffer: " + type);
        } else {
            if (!ShaderModBuffers.beginPlain(builder, type)) builder.begin(type.mode(), type.format());
            active.add(type);
        }
        return builder;
    }

    private BufferBuilder builderFor(RenderType type) {
        if (type.canConsolidateConsecutiveGeometry()) {
            BufferBuilder fixed = fixedBuffers.get(type);
            if (fixed != null) return fixed;
            Set<BufferBuilder> had = extra.get(type);
            if (had != null) return had.iterator().next();
        }
        BufferBuilder fresh = fromPool();
        extra.computeIfAbsent(type, k -> new LinkedHashSet<>()).add(fresh);
        return fresh;
    }

    /** builders not in use by any batch: one that is filling, or is already listed for this batch, is not given twice */
    private BufferBuilder fromPool() {
        for (BufferBuilder b : POOL) {
            if (!b.building() && !listed(b)) return b;
        }
        BufferBuilder b = new BufferBuilder(256);
        POOL.add(b);
        return b;
    }

    private boolean listed(BufferBuilder b) {
        for (Set<BufferBuilder> set : extra.values()) {
            if (set.contains(b)) return true;
        }
        return false;
    }

    @Override
    public void endLastBatch() {
        lastState = Optional.empty();
        extraFirst = false;
        RenderType[] order = new RenderType[active.size()];
        int n = 0;
        for (RenderType type : active) {
            if (!fixedBuffers.containsKey(type)) order[n++] = type;
        }
        Arrays.sort(order, 0, n, (a, b) -> Integer.compare(layerOrder(a), layerOrder(b)));
        for (int i = 0; i < n; i++) endBatch(order[i]);
    }

    @Override
    public void endBatch() {
        if (active.isEmpty()) {
            discard();
            return;
        }
        endLastBatch();
        for (RenderType type : fixedBuffers.keySet()) endBatch(type);
    }

    @Override
    public void endBatch(RenderType type) {
        boolean was = drawing;
        drawing = true;
        try {
            if (extraFirst) endLastBatch();
            ShaderModBuffers.extendedFormat(false);
            active.remove(type);
            Set<BufferBuilder> builders = extra.containsKey(type) ? extra.get(type)
                    : fixedBuffers.containsKey(type) ? Collections.singleton(fixedBuffers.get(type)) : Collections.emptySet();
            for (BufferBuilder builder : builders) {
                if (builder.building()) type.end(builder, RenderSystem.getVertexSorting());
            }
            extra.remove(type);
        } finally {
            ShaderModBuffers.extendedFormat(true);
            drawing = was;
        }
    }

    /** whatever is left unfinished is thrown away */
    public void discard() {
        lastState = Optional.empty();
        extraFirst = false;
        for (RenderType type : active) {
            Set<BufferBuilder> builders = extra.containsKey(type) ? extra.get(type)
                    : fixedBuffers.containsKey(type) ? Collections.singleton(fixedBuffers.get(type)) : Collections.emptySet();
            for (BufferBuilder builder : builders) {
                if (builder.building()) builder.end().release();
            }
        }
        active.clear();
        extra.clear();
    }

    /** textured layers by their texture: overlays of one entity texture over its base, text over everything */
    private static int layerOrder(RenderType type) {
        if (type == null) return Integer.MAX_VALUE;
        int order = 0;
        if (type instanceof RenderType.CompositeRenderType composite) {
            ResourceLocation texture = composite.state().textureState.cutoutTexture().orElse(null);
            if (texture != null) {
                String path = texture.getPath();
                if (path.startsWith("textures/entity/horse/")) {
                    String rest = path.substring("textures/entity/horse/".length());
                    return rest.startsWith("horse_markings") ? 2 : rest.startsWith("armor/") ? 3 : 1;
                }
                if (path.startsWith("textures/entity/villager/")) {
                    String rest = path.substring("textures/entity/villager/".length());
                    return rest.startsWith("type/") ? 2 : rest.startsWith("profession/") ? 3 : rest.startsWith("profession_level/") ? 4 : 1;
                }
                if (texture.equals(Sheets.ARMOR_TRIMS_SHEET)) order = 1;
                else if (type.name.startsWith("text") || type.name.startsWith("forge_text")) order = texture.getNamespace().equals("minecraft") ? 2 : 1;
            }
        }
        return !type.sortOnUpload ? order : 100000000 + order;
    }
}
