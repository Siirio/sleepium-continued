package dev.lull.optsupport;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.SodiumTerrainPipeline;
import net.irisshaders.iris.pipeline.WorldRenderingPipeline;
import net.irisshaders.iris.shadows.ShadowRenderTargets;
import net.irisshaders.iris.targets.RenderTarget;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL42C;
import org.lwjgl.opengl.GL43C;

/**
 * The shadow map split in two: the terrain layers (solid, cutout, cutout mipped) are drawn into the shadow targets only
 * when something they depend on changed, and copied from a kept image on the frames in between; entities, block entities
 * and the translucent layer are drawn every frame on top, as before. The terrain image depends on
 * <ul>
 *   <li>the chunk meshes of the sections inside the box the terrain is drawn from ({@link #meshChanged}; a
 *       translucent re-sort or a buffer move changes no pixel of these layers and does not count),</li>
 *   <li>the sun's angle (the cache is dropped when the sun moved by half a texel of the map's far edge: the same
 *       texel the pack's own shadow interval snaps to),</li>
 *   <li>the grid cell of the shadow camera (the map is centred on the camera snapped to the pack's interval, so
 *       the image is the same anywhere inside one cell) and the render distance,</li>
 *   <li>the pack: only a pack whose shadow programs read nothing that changes by itself between frames (time,
 *       frame counter, rain; the camera position only when it is read) and write nothing but the shadow targets
 *       (no geometry stage, no image or buffer writes) is cached,</li>
 * </ul>
 * and the terrain is drawn for the whole shadow volume (not just what the player's view sees) so one image serves
 * every way the player turns. No limit on frames and no skipped drawing: a frame that is not served from the copy draws
 * the terrain as the shader mod does.
 */
public final class ShadowTerrainCache {
    /** writes and removals of chunk meshes inside the kept image's box ({@link #meshChanged}); render thread */
    public static int meshVersion;
    private static final ShadowReuse reuse = new ShadowReuse();
    private static long bypassed;

    public static boolean useNativeFrustum() {
        if (!reuse.bypass(meshVersion)) return false;
        // Never serve a cached image across a frame rendered with a different frustum.
        valid = hitThisFrame = capturing = false;
        bypassed++;
        return true;
    }
    public static long hits, refreshes;
    /** why frames were drawn: a mesh inside the box, the camera's cell, the sun (or the render distance, or no image yet) */
    private static long forMesh, forCamera, forSun;
    /** how far from the camera, on each axis, the drawn terrain reaches; infinite when the frustum is not a box */
    private static double keyReach = Double.POSITIVE_INFINITY, pendingReach = Double.POSITIVE_INFINITY;

    private static final String[] CHANGES_BY_ITSELF = {"frameTimeCounter", "frameTime", "frameCounter", "worldTime", "worldDay",
            "rainStrength", "wetness", "thunderStrength", "sunAngle", "shadowAngle", "moonPhase", "currentDate", "currentTime", "fogDensity",
            "viewWidth", "viewHeight", "gbufferModelView", "gbufferProjection", "eyePosition", "playerLookVector", "relativeEyePosition",
            "heldItemId", "heldBlockLightValue", "isEyeInWater", "blindness", "darknessFactor", "nightVision", "playerMood", "entityId",
            "blockEntityId", "currentRenderedItemId", "velocity", "texelSize"};
    private static final String[] SIDE_EFFECTS = {"imageStore", "imageAtomic", "atomic", "buffer ", "std430", "writeonly", "gl_Layer", "gl_ViewportIndex"};

    private static WeakReference<Object> owner = new WeakReference<>(null);
    private static boolean eligible;
    private static boolean cameraDependent;
    private static int depthCopy;
    private static int[] terrainColors = new int[0];
    private static int[] colorCopies = new int[0];
    private static int copyWidth, copyHeight;
    private static boolean valid;
    private static int keyMesh, keyDistance, cellX, cellY, cellZ;
    private static double camX, camY, camZ;
    private static final float[] KEY_ROTATION = new float[9];
    /** the kept image was written and read back once without a GL error (see {@link #capture}) */
    private static boolean verified;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("sleep");

    // the frame's decision: set by decide, used by the three terrain layers and the copy back
    private static boolean hitThisFrame, capturing;
    private static int pendingMesh, pendingDistance, pendingCellX, pendingCellY, pendingCellZ;
    private static double pendingCamX, pendingCamY, pendingCamZ;
    private static final float[] PENDING_ROTATION = new float[9];

    private ShadowTerrainCache() {
    }

    /** the section at this block origin got or lost a mesh */
    public static void meshChanged(int originX, int originY, int originZ) {
        // the kept image's box, and while this frame draws a new one, the new box too
        if (inBox(originX, originY, originZ, camX, camY, camZ, keyReach)
                || capturing && inBox(originX, originY, originZ, pendingCamX, pendingCamY, pendingCamZ, pendingReach)) meshVersion++;
    }

    /** whether a section of 16 blocks at this origin can be drawn by a box of half-size {@code reach} around the camera */
    public static boolean inBox(int originX, int originY, int originZ, double x, double y, double z, double reach) {
        double half = reach + 16.0;   // the section's own half size and as much again for the culler's margins
        return Math.abs(originX + 8 - x) <= half && Math.abs(originY + 8 - y) <= half && Math.abs(originZ + 8 - z) <= half;
    }

    /** the box of the terrain this frame draws; after {@link #decide} */
    public static void reach(double blocks) {
        pendingReach = blocks;
    }

    /** the pack allows caching (analysed once per shadow renderer) */
    public static boolean eligible(Object renderer, ShadowRenderTargets targets) {
        if (owner.get() != renderer) {
            release();
            owner = new WeakReference<>(renderer);
            eligible = analyse(targets);
        }
        return eligible;
    }

    private static boolean analyse(ShadowRenderTargets targets) {
        cameraDependent = false;
        var caps = GL.getCapabilities();
        if (!(caps.OpenGL43 || caps.GL_ARB_copy_image) || !(caps.OpenGL42 || caps.GL_ARB_texture_storage))
            return refuse("the driver has no glCopyImageSubData or texture storage");
        // EmberLens can list a cleared index twice. A count cannot establish that every target is cleared.
        boolean hasColors = false;
        for (int i = 0; i < targets.getRenderTargetCount(); i++) {
            if (targets.get(i) == null) continue;
            hasColors = true;
            if (!targets.getBuffersToBeCleared().contains(i)) return refuse("a shadow colour buffer is not cleared every frame");
        }
        WorldRenderingPipeline pipeline = Iris.getPipelineManager().getPipelineNullable();
        if (!(pipeline instanceof IrisRenderingPipeline iris)) return refuse("no shader pipeline");
        SodiumTerrainPipeline terrain = iris.getSodiumTerrainPipeline();
        if (terrain == null || !terrain.hasShadowPass()) return refuse("the pack has no terrain shadow pass");
        // a stage the pack does not ship is a null getter result in Iris, not an empty Optional
        if (has(terrain.getShadowGeometryShaderSource()) || has(terrain.getShadowTessControlShaderSource())
                || has(terrain.getShadowTessEvalShaderSource())) return refuse("the pack's shadow program has a geometry or tessellation stage");
        List<Optional<String>> sources = java.util.Arrays.asList(terrain.getShadowVertexShaderSource(),
                terrain.getShadowFragmentShaderSource(), terrain.getShadowCutoutFragmentShaderSource());
        for (Optional<String> o : sources) {
            if (!has(o)) continue;
            String s = o.get();
            for (String t : SIDE_EFFECTS) if (s.contains(t)) return refuse("a shadow program writes more than the shadow targets (" + t.trim() + ")");
            for (String t : CHANGES_BY_ITSELF) if (usesUniform(s, t)) return refuse("a shadow program reads " + t + ", which changes between frames");
            if (usesUniform(s, "cameraPosition") || usesUniform(s, "previousCameraPosition")) cameraDependent = true;
        }
        // EmberLens binds this framebuffer for all three terrain layers. The other side of each
        // ping-pong pair is untouched by those draws and must keep its current contents.
        var framebuffer = terrain.getShadowFramebuffer();
        if (framebuffer == null) return refuse("no terrain shadow framebuffer");
        int[] attachments = new int[targets.getRenderTargetCount()];
        int count = 0;
        for (int i = 0; i < attachments.length; i++) {
            int texture = framebuffer.getColorAttachment(i);
            if (texture == 0) continue;
            if (!isShadowColor(targets, texture)) return refuse("unknown terrain shadow attachment");
            attachments[count++] = texture;
        }
        if (count == 0 && hasColors) return refuse("no recognized terrain shadow attachments");
        terrainColors = Arrays.copyOf(attachments, count);
        LOG.info("[sleep/shadowcache] on for this pack: the terrain layers of the shadow map are kept between frames (camera dependent: {})", cameraDependent);
        return true;
    }

    private static boolean isShadowColor(ShadowRenderTargets targets, int texture) {
        for (int i = 0; i < targets.getRenderTargetCount(); i++) {
            RenderTarget target = targets.get(i);
            if (target != null && (target.getMainTexture() == texture || target.getAltTexture() == texture)) return true;
        }
        return false;
    }

    private static boolean refuse(String why) {
        LOG.info("[sleep/shadowcache] off for this pack: {}", why);
        return false;
    }

    private static boolean has(Optional<String> source) {
        return source != null && source.isPresent();
    }

    /** the name appears as a word after its declaration or use: "uniform float frameTimeCounter;" or "frameTimeCounter * 2" */
    private static boolean usesUniform(String source, String name) {
        for (int at = source.indexOf(name); at >= 0; at = source.indexOf(name, at + 1)) {
            boolean before = at == 0 || !Character.isJavaIdentifierPart(source.charAt(at - 1));
            int end = at + name.length();
            boolean after = end >= source.length() || !Character.isJavaIdentifierPart(source.charAt(end));
            if (before && after) return true;
        }
        return false;
    }

    /**
     * at the start of a shadow frame's terrain setup (the shadow modelview is made): is the kept image still this
     * frame's terrain? Sets what the three layers do.
     */
    public static boolean decide(Matrix4f modelView, Vector3d camera, float interval, float halfPlane, int resolution, int renderDistance) {
        int meshes = meshVersion;
        boolean exact = cameraDependent || interval <= 0;
        hitThisFrame = false;
        capturing = false;
        float[] rot = PENDING_ROTATION;
        rot[0] = modelView.m00(); rot[1] = modelView.m01(); rot[2] = modelView.m02();
        rot[3] = modelView.m10(); rot[4] = modelView.m11(); rot[5] = modelView.m12();
        rot[6] = modelView.m20(); rot[7] = modelView.m21(); rot[8] = modelView.m22();
        pendingMesh = meshes;
        pendingReach = Double.POSITIVE_INFINITY;
        pendingDistance = renderDistance;
        if (interval > 0) {
            pendingCellX = (int) Math.floor(camera.x / interval);
            pendingCellY = (int) Math.floor(camera.y / interval);
            pendingCellZ = (int) Math.floor(camera.z / interval);
        } else {
            pendingCellX = pendingCellY = pendingCellZ = 0;
        }
        pendingCamX = camera.x;
        pendingCamY = camera.y;
        pendingCamZ = camera.z;
        if (valid && keyMesh == meshes && keyDistance == renderDistance && cellX == pendingCellX && cellY == pendingCellY && cellZ == pendingCellZ
                && (!exact || camX == camera.x && camY == camera.y && camZ == camera.z)
                && sunStepBelowHalfTexel(rot, resolution)) {
            hitThisFrame = true;
            hits++;
        } else {
            capturing = true;
            refreshes++;
            if (valid && keyMesh != meshes) forMesh++;
            else if (valid && (cellX != pendingCellX || cellY != pendingCellY || cellZ != pendingCellZ)) forCamera++;
            else forSun++;
        }
        reuse.record(hitThisFrame, meshes);
        if ((hits + refreshes) % 1200 == 0)
            LOG.info("[sleep/shadowcache] {} shadow frames served from the kept image, {} drawn (meshes {}, camera {}, sun and other {}, native frames {})",
                    hits, refreshes, forMesh, forCamera, forSun, bypassed);
        return hitThisFrame;
    }

    /**
     * the sun's rotation since the kept image, as the shift it makes at the far edge of the map, under half a texel
     * (1/resolution radian). The angle comes from the distance of the two rotations in double precision: the cosine
     * of a small angle in float is 1 within 1e-7, which reads as an angle of 4.5e-4 radian even for the same rotation.
     */
    private static boolean sunStepBelowHalfTexel(float[] rot, int resolution) {
        double sum = 0;
        for (int i = 0; i < 9; i++) {
            double d = (double) rot[i] - KEY_ROTATION[i];
            sum += d * d;
        }
        // |A - B| (Frobenius) of two rotations by an angle t is 2 * sqrt(2) * sin(t / 2)
        double angle = 2.0 * Math.asin(Math.min(1.0, Math.sqrt(sum) / (2.0 * Math.sqrt(2.0))));
        return angle < 1.0 / Math.max(1, resolution);
    }

    public static boolean hit() {
        return hitThisFrame;
    }

    public static boolean capturing() {
        return capturing;
    }

    // ---- the copies

    /**
     * the terrain layers were drawn: the targets' images kept. The first image of a set of textures is written and
     * read back at once and the GL error checked, so that a kept image that cannot be copied is never served (a hit
     * skips the terrain layers: a copy that does nothing would leave the shadow map empty).
     */
    public static void capture(ShadowRenderTargets targets) {
        if (!capturing) return;
        capturing = false;
        int depth = targets.getDepthTexture().getTextureId();
        int w = targets.getResolution(), h = w;
        if (!ensure(targets, w, h)) {
            disable("the textures that keep the image could not be made");
            return;
        }
        boolean first = !verified;
        if (first) while (GL11C.glGetError() != GL11C.GL_NO_ERROR) { /* errors of earlier calls are not this copy's */ }
        copy(depth, depthCopy, w, h);
        for (int i = 0; i < terrainColors.length; i++) copy(terrainColors[i], colorCopies[i], w, h);
        if (first) {
            restore(targets);   // the same bytes back into the targets: the way back is tried before a frame depends on it
            int error = GL11C.glGetError();
            if (error != GL11C.GL_NO_ERROR) {
                disable("copying the shadow map failed (GL error 0x" + Integer.toHexString(error) + ")");
                return;
            }
            verified = true;
        }
        System.arraycopy(PENDING_ROTATION, 0, KEY_ROTATION, 0, 9);
        keyMesh = pendingMesh;
        keyDistance = pendingDistance;
        cellX = pendingCellX;
        cellY = pendingCellY;
        cellZ = pendingCellZ;
        camX = pendingCamX;
        camY = pendingCamY;
        camZ = pendingCamZ;
        keyReach = pendingReach;
        valid = true;
    }

    /** the kept image cannot be made or copied on this driver or pack: the shadow pass is drawn as the shader mod does */
    private static void disable(String why) {
        LOG.warn("[sleep/shadowcache] switched off: {}", why);
        freeTextures();
        eligible = false;
    }

    /** the kept terrain image put back into the targets */
    public static void restore(ShadowRenderTargets targets) {
        copy(depthCopy, targets.getDepthTexture().getTextureId(), copyWidth, copyHeight);
        for (int i = 0; i < terrainColors.length; i++) copy(colorCopies[i], terrainColors[i], copyWidth, copyHeight);
    }

    private static boolean ensure(ShadowRenderTargets targets, int w, int h) {
        int slots = terrainColors.length;
        if (depthCopy != 0 && colorCopies.length == slots && copyWidth == w && copyHeight == h) return true;
        freeTextures();
        if (w <= 0 || h <= 0) return false;
        while (GL11C.glGetError() != GL11C.GL_NO_ERROR) { /* only this creation's errors are read below */ }
        copyWidth = w;
        copyHeight = h;
        boolean made = (depthCopy = like(targets.getDepthTexture().getTextureId(), w, h)) != 0;
        colorCopies = new int[slots];
        for (int i = 0; i < slots; i++) made &= (colorCopies[i] = like(terrainColors[i], w, h)) != 0;
        int error = GL11C.glGetError();
        if (!made || error != GL11C.GL_NO_ERROR) {
            if (error != GL11C.GL_NO_ERROR) LOG.warn("[sleep/shadowcache] texture storage for the kept image failed (GL error 0x{})", Integer.toHexString(error));
            freeTextures();
            return false;
        }
        return true;
    }

    // formats a texture can be created with that name no size: the driver may report the one it was created with
    private static final int GL_RED = 0x1903, GL_RGB = 0x1907, GL_RGBA = 0x1908, GL_RG = 0x8227, GL_DEPTH_COMPONENT = 0x1902, GL_DEPTH_STENCIL = 0x84F9;
    private static final int RED_SIZE = 0x805C, DEPTH_SIZE = 0x884A, RED_TYPE = 0x8C10, DEPTH_TYPE = 0x8C16, UNSIGNED_NORMALIZED = 0x8C17;

    /**
     * The sized internal format of the source, which texture storage needs. NVIDIA reports the format a texture was
     * created with: the unsized GL_RGBA or GL_DEPTH_COMPONENT of the shader mod's targets, which glTexStorage2D
     * refuses (GL_INVALID_ENUM). Such a format is named again from the bits and the kind of its components. 0: none.
     */
    private static int sizedFormat(int texture) {
        int previous = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D);
        GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, texture);
        int format = GL11C.glGetTexLevelParameteri(GL11C.GL_TEXTURE_2D, 0, GL11C.GL_TEXTURE_INTERNAL_FORMAT);
        int bits = GL11C.glGetTexLevelParameteri(GL11C.GL_TEXTURE_2D, 0, RED_SIZE);
        int depthBits = GL11C.glGetTexLevelParameteri(GL11C.GL_TEXTURE_2D, 0, DEPTH_SIZE);
        int type = GL11C.glGetTexLevelParameteri(GL11C.GL_TEXTURE_2D, 0, RED_TYPE);
        int depthType = GL11C.glGetTexLevelParameteri(GL11C.GL_TEXTURE_2D, 0, DEPTH_TYPE);
        GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, previous);
        switch (format) {
            case GL_DEPTH_COMPONENT:
                if (depthBits == 16) return 0x81A5;   // GL_DEPTH_COMPONENT16
                if (depthBits == 24) return 0x81A6;   // GL_DEPTH_COMPONENT24
                if (depthBits == 32) return depthType == GL11C.GL_FLOAT ? 0x8CAC : 0x81A7;   // GL_DEPTH_COMPONENT32F / 32
                return 0;
            case GL_DEPTH_STENCIL:
                return depthBits == 32 ? 0x8CAD : 0x88F0;   // GL_DEPTH32F_STENCIL8 / GL_DEPTH24_STENCIL8
            case GL_RED, GL_RG, GL_RGB, GL_RGBA: {
                int n = format == GL_RED ? 0 : format == GL_RG ? 1 : format == GL_RGB ? 2 : 3;
                if (type == GL11C.GL_FLOAT) {
                    if (bits == 16) return new int[] {0x822D, 0x822F, 0x881B, 0x881A}[n];   // R16F RG16F RGB16F RGBA16F
                    if (bits == 32) return new int[] {0x822E, 0x8230, 0x8815, 0x8814}[n];   // R32F RG32F RGB32F RGBA32F
                    return 0;
                }
                if (type == UNSIGNED_NORMALIZED) {
                    if (bits == 8) return new int[] {0x8229, 0x822B, 0x8051, 0x8058}[n];    // R8 RG8 RGB8 RGBA8
                    if (bits == 16) return new int[] {0x822A, 0x822C, 0x8054, 0x805B}[n];  // R16 RG16 RGB16 RGBA16
                }
                return 0;
            }
            default:
                return format;   // already sized
        }
    }

    /** a texture of the same internal format as the source, one level; 0 when its format cannot be named */
    private static int like(int source, int w, int h) {
        int format = sizedFormat(source);
        if (format == 0) {
            LOG.warn("[sleep/shadowcache] the format of shadow texture {} cannot be named", source);
            return 0;
        }
        int previous = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D);
        int id = GL11C.glGenTextures();
        GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, id);
        GL42C.glTexStorage2D(GL11C.GL_TEXTURE_2D, 1, format, w, h);
        // one level: a mipmapped filter would name the texture incomplete
        GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_NEAREST);
        GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_NEAREST);
        GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, previous);
        return id;
    }

    private static void copy(int from, int to, int w, int h) {
        if (from == 0 || to == 0) return;
        GL43C.glCopyImageSubData(from, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0, to, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0, w, h, 1);
    }

    private static void freeTextures() {
        if (depthCopy != 0) GL11C.glDeleteTextures(depthCopy);
        for (int t : colorCopies) if (t != 0) GL11C.glDeleteTextures(t);
        depthCopy = 0;
        colorCopies = new int[0];
        valid = false;
        verified = false;
    }

    /** the shadow targets are destroyed (pipeline rebuilt, pack switched, shaders off): the kept image goes with them */
    public static void release() {
        if (hits + refreshes > 0)
            LOG.info("[sleep/shadowcache] {} shadow frames served from the kept image, {} drawn", hits, refreshes);
        if (bypassed != 0) LOG.info("[sleep/shadowcache] {} native frames during mesh changes", bypassed);
        reuse.reset();
        bypassed = hits = refreshes = 0;
        forMesh = forCamera = forSun = 0;
        freeTextures();
        terrainColors = new int[0];
        owner = new WeakReference<>(null);
        eligible = false;
    }
}
