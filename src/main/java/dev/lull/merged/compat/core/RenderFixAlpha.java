package dev.lull.merged.compat.core;

import java.io.InputStream;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Whether a translucent model needs blending at all: every texture one of its faces uses has only alpha 0 or 255 in
 * every pixel of its PNG (all animation frames are in the PNG) and is not an interpolated animation. The same rule as
 * tools/render_fix_report.py.
 */
public final class RenderFixAlpha {
    private static final int BINARY = 0, BLENDED = 1, INTERPOLATED = 2, MISSING = 3, UNREADABLE = 4;
    private static final String[] WHY = {"", "blended alpha", "interpolated animation", "missing texture", "unreadable texture"};

    private RenderFixAlpha() {
    }

    /** null when the model can be drawn cutout, else why not */
    public static String blockedBy(BlockModel owner) {
        if (owner.customData.hasCustomGeometry()) return "custom geometry";
        @SuppressWarnings("deprecation")
        List<BlockElement> elements = owner.getElements();
        Set<String> references = new LinkedHashSet<>();
        for (BlockElement element : elements) {
            for (BlockElementFace face : element.faces.values()) references.add(face.texture);
        }
        if (references.isEmpty()) return "no faces";
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        for (String reference : references) {
            Material material = owner.getMaterial(reference);
            ResourceLocation texture = material.texture();
            if (!TextureAtlas.LOCATION_BLOCKS.equals(material.atlasLocation())) return "texture outside the block atlas";
            if (MissingTextureAtlasSprite.getLocation().equals(texture)) return WHY[MISSING];
            int verdict = verdict(resources, texture);
            if (verdict != BINARY) return WHY[verdict];
        }
        return null;
    }

    private static int verdict(ResourceManager resources, ResourceLocation texture) {
        Integer known = RenderFixStats.cachedTexture(texture);
        if (known != null) return known;
        int verdict = read(resources, new ResourceLocation(texture.getNamespace(), "textures/" + texture.getPath() + ".png"));
        RenderFixStats.cacheTexture(texture, verdict);
        return verdict;
    }

    private static int read(ResourceManager resources, ResourceLocation png) {
        Optional<Resource> found = resources.getResource(png);
        if (found.isEmpty()) return MISSING;
        try {
            Optional<AnimationMetadataSection> animation = found.get().metadata().getSection(AnimationMetadataSection.SERIALIZER);
            if (animation.isPresent() && animation.get().isInterpolatedFrames()) return INTERPOLATED;
            try (InputStream in = found.get().open(); NativeImage image = NativeImage.read(in)) {
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int alpha = image.getPixelRGBA(x, y) >>> 24;
                        if (alpha != 0 && alpha != 255) return BLENDED;
                    }
                }
            }
            return BINARY;
        } catch (Exception | LinkageError unreadable) {
            return UNREADABLE;
        }
    }
}
