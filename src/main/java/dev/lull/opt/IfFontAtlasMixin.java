package dev.lull.opt;

import dev.lull.optsupport.FontAtlasSize;
import net.minecraft.client.gui.font.FontTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link FontAtlasSize}: each texture keeps the side it was made with. */
@Mixin(FontTexture.class)
public abstract class IfFontAtlasMixin {
    @Unique private int sleep$side;

    @Unique
    private int sleep$side() {
        if (sleep$side == 0) sleep$side = FontAtlasSize.now();
        return sleep$side;
    }

    @ModifyConstant(method = {"<init>", "dumpContents"}, constant = @Constant(intValue = 256))
    private int sleep$intSide(int vanilla) {
        return sleep$side();
    }

    @ModifyConstant(method = "add", constant = @Constant(floatValue = 256.0F))
    private float sleep$floatSide(float vanilla) {
        return sleep$side();
    }
}
