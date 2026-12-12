package dev.lull.merged.hudbatch;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;

/**
 * The elements of the screen (hotbar, hearts, chat...) written into shared buffers and drawn once per element instead of
 * one draw per quad. From ImmediatelyFast (RaphiMC, LGPL-3.0-or-later): BatchingBuffers, BatchingRenderLayers and the
 * state records. begin() and end() may nest. Anything drawn at once while a batch holds data forces the batch out first.
 */
public final class HudBatching {
    /** what fills, textures and text, and items are written into while batching; null outside */
    public static MultiBufferSource fill, texture, text, items, overlay;

    /** off: nothing new is batched (the picture comparison of a test run flips it) */
    public static boolean enabled = true;

    private static final HudBatch HUD = new HudBatch();
    private static final HudBatch OVERLAY = new HudBatch();
    private static ItemModelBatch models;
    private static MultiBufferSource heldFill, heldText, heldTexture;
    private static int depth, overlayDepth;
    private static boolean forcing;

    private HudBatching() {}

    public static void begin() {
        if (depth++ > 0 || !enabled || !ShaderModBuffers.usable() || !RenderSystem.isOnRenderThread()) return;
        if (models == null) models = ItemModelBatch.create();
        fill = texture = text = HUD;
        items = models;
        overlay = OVERLAY;
    }

    public static void end() {
        if (--depth > 0 || fill == null) return;
        fill = texture = text = null;
        items = overlay = null;
        State state = State.now();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        HUD.endBatch();
        models.endBatch();
        OVERLAY.endBatch();
        state.apply();
    }

    public static boolean active() {
        return fill != null || items != null;
    }

    /** draws what is held now, in the order it was meant to appear */
    public static void flush() {
        if (!active() || forcing || HudBatch.drawing || !(HUD.hasData() || models.hasData() || OVERLAY.hasData())) return;
        forcing = true;
        try {
            State state = State.now();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            HUD.endBatch();
            models.endBatch();
            OVERLAY.endBatch();
            state.apply();
        } finally {
            forcing = false;
        }
    }

    /** an item's count and damage bar go over the items: into their own batch */
    public static void beginOverlay() {
        if (overlay == null || overlayDepth++ > 0) return;
        heldFill = fill;
        heldText = text;
        heldTexture = texture;
        fill = text = texture = overlay;
    }

    public static void endOverlay() {
        if (overlayDepth == 0 || --overlayDepth > 0) return;
        fill = heldFill;
        text = heldText;
        texture = heldTexture;
    }

    /** the blend and depth state a texture quad was queued with */
    public record Blend(boolean blend, boolean depth, int srcRgb, int srcAlpha, int dstRgb, int dstAlpha, int depthFunc) {
        public static Blend now() {
            return new Blend(GlStateManager.BLEND.mode.enabled, GlStateManager.DEPTH.mode.enabled, GlStateManager.BLEND.srcRgb,
                    GlStateManager.BLEND.srcAlpha, GlStateManager.BLEND.dstRgb, GlStateManager.BLEND.dstAlpha, GlStateManager.DEPTH.func);
        }

        void apply() {
            if (blend) RenderSystem.enableBlend();
            else RenderSystem.disableBlend();
            RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (depth) RenderSystem.enableDepthTest();
            else RenderSystem.disableDepthTest();
            RenderSystem.depthFunc(depthFunc);
        }
    }

    private record State(int texture0, int texture1, int texture2, ShaderInstance program, float[] color, float lineWidth, Blend blend) {
        static State now() {
            return new State(RenderSystem.getShaderTexture(0), RenderSystem.getShaderTexture(1), RenderSystem.getShaderTexture(2),
                    RenderSystem.getShader(), RenderSystem.getShaderColor().clone(), RenderSystem.getShaderLineWidth(), Blend.now());
        }

        void apply() {
            RenderSystem.setShaderTexture(0, texture0);
            RenderSystem.setShaderTexture(1, texture1);
            RenderSystem.setShaderTexture(2, texture2);
            RenderSystem.setShader(() -> program);
            RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
            RenderSystem.lineWidth(lineWidth);
            blend.apply();
        }
    }

    /** the program and tint the game itself would draw this quad with: a plain picture and a coloured one differ */
    private static final class Textured extends RenderType {
        private static final Deque<Blend> BEFORE = new ArrayDeque<>();

        Textured(Key k) {
            super("sleepium_hud_texture", k.colored() ? DefaultVertexFormat.POSITION_COLOR_TEX : DefaultVertexFormat.POSITION_TEX,
                    VertexFormat.Mode.QUADS, 2048, false, false, () -> {
                BEFORE.push(Blend.now());
                k.blend().apply();
                RenderSystem.setShaderTexture(0, k.texture());
                RenderSystem.setShaderColor(k.red(), k.green(), k.blue(), k.alpha());
                RenderSystem.setShader(k.colored() ? GameRenderer::getPositionColorTexShader : GameRenderer::getPositionTexShader);
            }, () -> {
                RenderSystem.setShaderColor(1, 1, 1, 1);
                BEFORE.pop().apply();
            });
        }
    }

    private record Key(int texture, Blend blend, boolean colored, float red, float green, float blue, float alpha) {}

    private static final Map<Key, RenderType> TEXTURED = new HashMap<>();

    /** the layer for a texture quad queued now: its tint is the shader colour of this moment */
    public static RenderType textured(int id, boolean colored) {
        float[] c = RenderSystem.getShaderColor();
        return TEXTURED.computeIfAbsent(new Key(id, Blend.now(), colored, c[0], c[1], c[2], c[3]), Textured::new);
    }
}
