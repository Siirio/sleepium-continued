package dev.lull.optsupport;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Filled maps share 2048x2048 textures (256 maps each), so maps next to each other are drawn in one call. After
 * ImmediatelyFast's map_atlas_generation (RaphiMC, LGPL-3.0-or-later). The atlas has GPU storage only: each map's own
 * pixels are sent into its slot, after vanilla and other mods have written them. Render thread.
 */
public final class MapAtlas {
    private MapAtlas() {}

    public static final int SIZE = 2048, MAP = 128;
    private static final int PER_ROW = SIZE / MAP, PER_ATLAS = PER_ROW * PER_ROW;
    private static final List<Sheet> SHEETS = new ArrayList<>();
    private static int used;

    private static final class Sheet extends AbstractTexture {
        final ResourceLocation name;

        Sheet(int index) {
            name = new ResourceLocation("sleepium", "map_atlas/" + index);
            TextureUtil.prepareImage(getId(), SIZE, SIZE);
            Minecraft.getInstance().getTextureManager().register(name, this);
        }

        @Override
        public void load(ResourceManager resources) {}   // nothing on disk: filled from the maps
    }

    /** one map's square in a sheet */
    public record Slot(AbstractTexture sheet, ResourceLocation name, int x, int y) {
        public void upload(NativeImage pixels) {
            sheet.bind();
            pixels.upload(0, x, y, 0, 0, MAP, MAP, false, false);
        }

        public float u(float u) { return (x + u * MAP) / SIZE; }

        public float v(float v) { return (y + v * MAP) / SIZE; }
    }

    public static Slot next() {
        int index = used++, sheet = index / PER_ATLAS, at = index % PER_ATLAS;
        if (sheet == SHEETS.size()) SHEETS.add(new Sheet(sheet));
        Sheet s = SHEETS.get(sheet);
        return new Slot(s, s.name, at % PER_ROW * MAP, at / PER_ROW * MAP);
    }

    /** the renderer dropped every map: the sheets go with them (registered again under the same names when needed) */
    public static void clear() {
        for (Sheet s : SHEETS) s.releaseId();
        SHEETS.clear();
        used = 0;
    }
}
