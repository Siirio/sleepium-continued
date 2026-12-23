package dev.lull.nat;

import com.mojang.blaze3d.platform.NativeImage;

/**
 * The interpolated frame of an animated texture in Rust (native/src/blend.rs): one call for the whole frame instead of
 * two bounds-checked pixel reads and one write per pixel. Called only from hooks BlendMixinPlugin installs, which needs
 * the loaded library.
 */
public final class Blend {
    private Blend() {}

    /**
     * Writes {@code out} from the two frames of {@code sheet} at (ax, ay) and (bx, by), {@code mix} the weight of the
     * first. False with nothing written when an image is not an open RGBA one or a frame is outside the sheet: the
     * caller's own loop then runs and throws what it throws without this hook.
     */
    public static boolean frame(NativeImage out, NativeImage sheet, int ax, int ay, int bx, int by, double mix) {
        if (out.format() != NativeImage.Format.RGBA || sheet.format() != NativeImage.Format.RGBA) return false;
        NativeStats.count(NativeStats.Kernel.BLEND);
        return frameRaw(out.pixels, sheet.pixels, pair(out.getWidth(), out.getHeight()),
                pair(sheet.getWidth(), sheet.getHeight()), pair(ax, ay), pair(bx, by), mix) == 0;
    }

    static long pair(int high, int low) {
        return (long) high << 32 | low & 0xFFFFFFFFL;
    }

    static native int frameRaw(long out, long sheet, long size, long sheetSize, long a, long b, double mix);
}
