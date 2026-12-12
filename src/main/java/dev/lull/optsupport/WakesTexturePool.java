package dev.lull.optsupport;

import com.mojang.blaze3d.platform.TextureUtil;

/**
 * WakesTexturePoolMixin's pool of GL texture ids. Taken and given on the thread that runs Wakes (its texture calls are
 * GL calls). Bounded: past CAP ids a closed texture is deleted as before. Check mode
 * ({@code -Dlab.verify.WakesTexturePoolMixin=true}): after each construction the texture's size and format are read
 * back from GL and compared with what Wakes asked for and with a fresh texture's; a difference is a MISMATCH.
 */
public final class WakesTexturePool {
    private WakesTexturePool() {}

    public static final boolean VERIFY = Boolean.getBoolean("lab.verify.WakesTexturePoolMixin");
    private static final int CAP = Integer.getInteger("sleep.wakes.texturePool", 256);

    private static final java.util.ArrayDeque<Integer> FREE = new java.util.ArrayDeque<>();
    public static long taken, fresh, given, deleted;
    /** whether the last take() handed out a pooled id (for the check) */
    private static boolean lastPooled;

    public static synchronized int take() {
        Integer id = FREE.pollLast();
        lastPooled = id != null;
        if (id != null) {
            taken++;
            return id;
        }
        fresh++;
        return TextureUtil.generateTextureId();
    }

    public static synchronized void give(int id) {
        if (FREE.size() < CAP) {
            FREE.addLast(id);
            given++;
            return;
        }
        deleted++;
        TextureUtil.releaseTextureId(id);
    }

    /** deletes every pooled id (Wakes' reset and kill) */
    public static synchronized void drain() {
        for (Integer id; (id = FREE.pollFirst()) != null; ) TextureUtil.releaseTextureId(id);
    }

    private static long checks, mismatches;
    private static int freshFormat = -1;

    /** check mode: the texture just constructed (still bound) has Wakes' size and a fresh texture's format */
    public static synchronized void verify(int id, int side) {
        checks++;
        int w = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH);
        int h = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT);
        int f = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_INTERNAL_FORMAT);
        int bound = org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D);
        if (!lastPooled && freshFormat < 0) freshFormat = f;
        boolean ok = bound == id && w == side && h == side && (freshFormat < 0 || f == freshFormat);
        if (!ok) {
            mismatches++;
            System.out.println("[sleep/verify] WakesTexturePoolMixin MISMATCH: id " + id + (lastPooled ? " (pooled)" : " (fresh)") + " bound " + bound + " size " + w + "x" + h
                    + " (wanted " + side + ") format " + f + " (fresh " + freshFormat + ") (" + mismatches + ")");
        }
        HotspotHooks.verifyLog("WakesTexturePoolMixin", "textures made " + checks + ": pooled ids " + taken + ", fresh " + fresh + ", given back " + given
                + ", deleted past the cap " + deleted + ", pool " + FREE.size() + ", mismatches " + mismatches, checks);
    }
}
