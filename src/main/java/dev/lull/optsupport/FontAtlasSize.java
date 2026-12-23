package dev.lull.optsupport;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * The glyph atlas side: 2048 instead of vanilla's 256, so a text rarely switches textures. After ImmediatelyFast's
 * font_atlas_resizing (RaphiMC, LGPL-3.0-or-later). A resource pack with text shaders of its own may count on 256:
 * then 256 stays.
 */
public final class FontAtlasSize {
    private FontAtlasSize() {}

    private static final String[] SHADERS = {"rendertype_text", "rendertype_text_intensity", "rendertype_text_see_through",
            "rendertype_text_intensity_see_through", "rendertype_text_background", "rendertype_text_background_see_through"};

    public static int now() {
        var resources = Minecraft.getInstance().getResourceManager();
        for (String name : SHADERS)
            for (String ext : new String[] {".vsh", ".fsh"}) {
                var found = resources.getResource(new ResourceLocation("shaders/core/" + name + ext));
                if (found.isPresent() && !found.get().sourcePackId().equals("vanilla")) return 256;
            }
        return 2048;
    }
}
