package dev.lull.optsupport;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.Util;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * A texture first bound in play is decoded (PNG to pixels) by the render thread at that moment: one hot caller held
 * 64 s of the stutter log's frames. The textures that were decoded there in earlier runs are listed on disk; at each
 * resource reload workers decode them from the same resource manager, and the render thread then takes the decoded
 * picture instead of decoding. Decoding is the same code (TextureImage.load) on another thread; only the upload to GL
 * stays on the render thread. A picture the render thread decoded first is not kept (the worker closes its copy).
 * Equal pictures (the same pixels under two names) are held once while they wait (SharedPictures).
 */
public final class TexturePrebuild {
    private static final Path LIST = FMLPaths.GAMEDIR.get().resolve("sleepium-cache").resolve("first-bind.txt");
    private static final Object TAKEN = new Object();
    private static final Map<ResourceLocation, Object> READY = new ConcurrentHashMap<>();
    private static final SharedPictures<NativeImage> PICTURES = new SharedPictures<>(TexturePrebuild::samePixels, TexturePrebuild::copy, NativeImage::close);
    private static final Set<ResourceLocation> LEARNED = ConcurrentHashMap.newKeySet();
    private static volatile boolean loaded;
    /** counts the reloads: a worker of an earlier one must not hand its picture (of the old resource packs) to this one */
    private static int generation;
    public static volatile int prebuilt, taken, learnedNow;
    private static final AtomicInteger shared = new AtomicInteger();
    private static final AtomicLong sharedBytes = new AtomicLong();

    /** a waiting texture: what was loaded for this name, its own picture, and the held one equal to it */
    private record Waiting(SimpleTexture.TextureImage loaded, NativeImage own, SharedPictures.Holder<NativeImage> held) {
    }

    private TexturePrebuild() {
    }

    /** the textures listed from earlier runs (the start's summary) */
    public static int listed() {
        return LEARNED.size();
    }

    private static void loadList() {
        if (loaded) return;
        synchronized (LEARNED) {
            if (loaded) return;
            try {
                if (Files.isRegularFile(LIST))
                    for (String line : Files.readAllLines(LIST, StandardCharsets.UTF_8)) {
                        ResourceLocation id = ResourceLocation.tryParse(line.trim());
                        if (id != null) LEARNED.add(id);
                    }
            } catch (IOException e) {
                System.out.println("[sleep/opt] texture list unreadable: " + e);
            }
            loaded = true;
        }
    }

    /** a resource reload begins: the pictures of the last one are dropped, the listed textures decoded on workers */
    public static void reload(ResourceManager resources) {
        loadList();
        int reload;
        synchronized (READY) {
            reload = ++generation;
            for (Object o : READY.values()) if (o instanceof Waiting w) PICTURES.drop(w.held());
            READY.clear();
            shared.set(0);
            sharedBytes.set(0);
        }
        List<ResourceLocation> todo = new ArrayList<>(LEARNED);
        AtomicInteger left = new AtomicInteger(todo.size());
        for (ResourceLocation id : todo) Util.backgroundExecutor().execute(() -> {
            decode(resources, id, reload);
            if (left.decrementAndGet() == 0)
                System.out.println("[sleep/opt] texture prebuild: " + todo.size() + " listed, " + shared + " equal to another held once ("
                        + sharedBytes.get() / 1024 + " KiB)");
        });
    }

    private static void decode(ResourceManager resources, ResourceLocation id, int reload) {
        SimpleTexture.TextureImage image;
        NativeImage pixels;
        try {
            image = SimpleTexture.TextureImage.load(resources, id);
            image.throwIfError();
            pixels = image.getImage();
        } catch (IOException | RuntimeException e) {
            return;   // missing now: the render thread meets the same absence when it binds
        }
        int hash = hash(pixels);
        synchronized (READY) {
            if (reload != generation || READY.containsKey(id)) {   // stale, or the render thread decoded it already
                image.close();
                return;
            }
            SharedPictures.Holder<NativeImage> held = PICTURES.add(pixels, hash);
            if (!held.holds(pixels)) {
                shared.incrementAndGet();
                sharedBytes.addAndGet(4L * pixels.getWidth() * pixels.getHeight());
            }
            READY.put(id, new Waiting(image, pixels, held));
        }
        prebuilt++;
    }

    /** the render thread needs the texture's picture: the worker's, if it is there (it is then removed: used once) */
    public static SimpleTexture.TextureImage take(ResourceLocation id) {
        Object o = READY.remove(id);
        if (o instanceof Waiting w) {
            taken++;
            NativeImage pixels = PICTURES.take(w.held());
            return pixels == w.own() ? w.loaded() : new SimpleTexture.TextureImage(w.loaded().getTextureMetadata(), pixels);
        }
        // a worker finishing later closes its copy (putIfAbsent: a picture it put just now stays until the reload)
        if (LEARNED.contains(id)) READY.putIfAbsent(id, TAKEN);
        return null;
    }

    private static int hash(NativeImage image) {
        if (image.format() != NativeImage.Format.RGBA) return System.identityHashCode(image);
        int hash = 31 * image.getWidth() + image.getHeight();
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) hash = 31 * hash + image.getPixelRGBA(x, y);
        return hash;
    }

    /** RGBA pictures only (what a PNG decodes to); any other format stays its own */
    private static boolean samePixels(NativeImage a, NativeImage b) {
        if (a.format() != NativeImage.Format.RGBA || b.format() != NativeImage.Format.RGBA
                || a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return false;
        for (int y = 0; y < a.getHeight(); y++)
            for (int x = 0; x < a.getWidth(); x++) if (a.getPixelRGBA(x, y) != b.getPixelRGBA(x, y)) return false;
        return true;
    }

    private static NativeImage copy(NativeImage image) {
        NativeImage copy = new NativeImage(image.format(), image.getWidth(), image.getHeight(), false);
        copy.copyFrom(image);
        return copy;
    }

    /** the render thread decoded a texture itself: it is listed, so the next run decodes it before it is bound */
    public static void learn(ResourceLocation id) {
        if (!RenderSystem.isOnRenderThread()) return;
        loadList();
        if (!LEARNED.add(id)) return;
        learnedNow++;
        Util.ioPool().execute(() -> {
            try {
                Files.createDirectories(LIST.getParent());
                Files.writeString(LIST, id + System.lineSeparator(), StandardCharsets.UTF_8,
                        java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            } catch (IOException e) {
                System.out.println("[sleep/opt] texture list not written: " + e);
            }
        });
    }
}
