package dev.lull.optsupport;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL41;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * Linked shader programs kept on disk (GL program binaries) and loaded back instead of linking again. The file name is a
 * hash of what goes into the link as the driver has it - the attached shaders' sources, the attribute names bound - and
 * of the driver itself, so a changed shader, resource pack or driver finds no file and links as before. Render thread.
 */
public final class ShaderBinaryCache {
    private static final long MAX_BYTES = 128L << 20;
    private static final Map<Integer, StringBuilder> BOUND = new HashMap<>();
    private static Path directory;
    private static String driver;
    private static Boolean usable;
    /** programs restored from a file, linked although a file was looked for, files handed to the writer (the start's summary) */
    public static volatile int hits, misses, queued;

    private ShaderBinaryCache() {
    }

    /** an attribute bound before a link: not readable back from GL until the program is linked */
    public static void bound(int program, int index, CharSequence name) {
        if (BOUND.size() > 256) BOUND.clear();   // programs of mods that link on their own
        BOUND.computeIfAbsent(program, k -> new StringBuilder()).append(index).append('=').append(name).append(';');
    }

    /** @param cache false: a program this cache leaves alone (a shader class of another mod) */
    public static void link(int program, boolean cache, IntConsumer link) {
        StringBuilder bound = BOUND.remove(program);
        Path file = null;
        try {
            if (cache && usable()) file = directory.resolve(key(program, bound == null ? "" : bound.toString()) + ".bin");
            if (file != null && restore(program, file)) {
                hits++;
                return;
            }
            if (file != null) misses++;
            if (file != null) GL41.glProgramParameteri(program, GL41.GL_PROGRAM_BINARY_RETRIEVABLE_HINT, GL11.GL_TRUE);
        } catch (Throwable t) {
            failed(t);
            file = null;
        }
        link.accept(program);
        try {
            if (file != null) capture(program, file);
        } catch (Throwable t) {
            failed(t);
        }
    }

    private static void failed(Throwable t) {
        usable = false;
        System.out.println("[sleep/opt] shader binary cache off: " + t);
    }

    private static boolean usable() throws IOException {
        if (usable != null) return usable;
        usable = (GL.getCapabilities().OpenGL41 || GL.getCapabilities().GL_ARB_get_program_binary)
                && GL11.glGetInteger(GL41.GL_NUM_PROGRAM_BINARY_FORMATS) > 0;
        if (!usable) return false;
        driver = GL11.glGetString(GL11.GL_VENDOR) + '\n' + GL11.glGetString(GL11.GL_RENDERER) + '\n'
                + GL11.glGetString(GL11.GL_VERSION) + '\n' + GL11.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION);
        directory = FMLPaths.GAMEDIR.get().resolve("sleepium-cache").resolve("shaders");
        Files.createDirectories(directory);
        prune();
        return true;
    }

    /** old drivers' and packs' files are never read again: start over once they add up */
    private static void prune() throws IOException {
        List<Path> files;
        try (Stream<Path> list = Files.list(directory)) {
            files = list.toList();
        }
        long bytes = 0;
        for (Path f : files) bytes += Files.size(f);
        if (bytes > MAX_BYTES) for (Path f : files) Files.deleteIfExists(f);
    }

    private static String key(int program, String bound) {
        List<String> shaders = new ArrayList<>();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer count = stack.mallocInt(1);
            IntBuffer ids = stack.mallocInt(8);
            GL20.glGetAttachedShaders(program, count, ids);
            for (int i = 0; i < count.get(0); i++) {
                int shader = ids.get(i);
                shaders.add(GL20.glGetShaderi(shader, GL20.GL_SHADER_TYPE) + "\n" + GL20.glGetShaderSource(shader));
            }
        }
        Collections.sort(shaders);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            update(digest, driver);
            update(digest, bound);
            for (String s : shaders) update(digest, s);
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void update(MessageDigest digest, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(4).putInt(0, bytes.length));
        digest.update(bytes);
    }

    /** file: the binary's format (4 bytes), then the binary */
    private static boolean restore(int program, Path file) throws IOException {
        if (!Files.isRegularFile(file)) return false;
        byte[] stored = Files.readAllBytes(file);
        if (stored.length <= 4) return false;
        ByteBuffer binary = MemoryUtil.memAlloc(stored.length - 4);
        try {
            binary.put(stored, 4, stored.length - 4).flip();
            GL41.glProgramBinary(program, ByteBuffer.wrap(stored).getInt(0), binary);
        } finally {
            MemoryUtil.memFree(binary);
        }
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != 0) return true;
        GL11.glGetError();   // a driver that refuses the binary may flag it; the link that follows replaces the program
        return false;
    }

    private static void capture(int program, Path file) {
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0) return;
        int size = GL20.glGetProgrami(program, GL41.GL_PROGRAM_BINARY_LENGTH);
        if (size <= 0 || size > 16 << 20) return;
        ByteBuffer binary = MemoryUtil.memAlloc(size);
        byte[] stored;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer length = stack.mallocInt(1);
            IntBuffer format = stack.mallocInt(1);
            GL41.glGetProgramBinary(program, length, format, binary);
            if (length.get(0) <= 0) return;
            stored = new byte[4 + length.get(0)];
            ByteBuffer.wrap(stored).putInt(0, format.get(0));
            binary.get(0, stored, 4, length.get(0));
        } finally {
            MemoryUtil.memFree(binary);
        }
        queued++;
        Util.ioPool().execute(() -> write(file, stored));
    }

    private static void write(Path file, byte[] bytes) {
        try {
            Path part = Files.createTempFile(file.getParent(), "part", ".tmp");
            Files.write(part, bytes);
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.out.println("[sleep/opt] shader binary not cached: " + e);
        }
    }
}
