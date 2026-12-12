package dev.lull.optsupport;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Sleepium's calls into the chunk renderer installed beside it, each made only when that renderer has the class. Embium is
 * a mod of its own and optional here: without a renderer, or with another build under the mod id {@code embeddium}, these
 * calls do nothing. The renderer's classes are named only inside the nested classes, so they load only when present.
 */
public final class RendererBridge {
    /** a Sodium-based renderer: Embium, Embeddium or Emberbium */
    private static final boolean SODIUM = installed();
    private static final boolean EMBIUM = SODIUM && Takeovers.embiumInstalled();

    private RendererBridge() {}

    private static boolean installed() {
        var mods = net.minecraftforge.fml.loading.LoadingModList.get();
        return mods != null && mods.getModFileById("embeddium") != null;
    }

    /** A sprite drawn by Sleepium: the renderer animates only the sprites it knows were seen. */
    public static void markSpriteActive(TextureAtlasSprite sprite) {
        if (SODIUM) Sodium.markSpriteActive(sprite);
    }

    /** The same for a particle drawn without its own render method. */
    public static void markSprite(Particle particle) {
        if (EMBIUM) Embium.markSprite(particle);
    }

    /** The builder behind the renderer's wrapper, or the argument itself. */
    public static VertexConsumer unwrap(VertexConsumer vc) {
        return SODIUM ? Sodium.unwrap(vc) : vc;
    }

    /** Embium's fast quad writers offer their quads to Sleepium's drawing first. */
    public static void offerQuads() {
        if (EMBIUM) Embium.offerQuads();
    }

    private static final class Sodium {
        static void markSpriteActive(TextureAtlasSprite sprite) {
            me.jellysquid.mods.sodium.client.render.texture.SpriteUtil.markSpriteActive(sprite);
        }

        static VertexConsumer unwrap(VertexConsumer vc) {
            return vc instanceof me.jellysquid.mods.sodium.client.render.vertex.buffer.SodiumBufferBuilder wrapper
                    ? wrapper.getOriginalBufferBuilder() : vc;
        }
    }

    private static final class Embium {
        static void markSprite(Particle particle) {
            if (particle instanceof org.embeddedt.embeddium.render.SpriteTickingParticle s) s.embeddium$markSprite();
        }

        static void offerQuads() {
            if (org.embeddedt.embeddium.render.SleepiumTakeovers.quads == null)
                org.embeddedt.embeddium.render.SleepiumTakeovers.quads = QuadGpu::put;
        }
    }
}
