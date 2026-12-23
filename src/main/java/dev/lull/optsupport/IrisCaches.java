package dev.lull.optsupport;

import com.google.common.collect.ImmutableSet;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import net.minecraft.Util;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL41;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * What the shader mod (Emberlens) computes the same way at every start, kept on disk: the GLSL preprocessing of a pack's
 * programs (JCPP; a single comment scan took 13.5 s of a frame in the stutter log) and the linked programs of the
 * pack (glGetProgramBinary; the compile and link of one program took up to 16 s of a frame). Each file is named by a
 * hash of everything the result is made of (the driver too, for a binary), so a changed pack, define, option or
 * driver finds no file and the work is done as before, once. Nothing here limits or drops work: a hit replaces the
 * computation by a file read, a miss computes as the shader mod does and stores the result off the render thread.
 */
public final class IrisCaches {
    private static final int RETRIEVABLE_HINT = 0x8257;
    private static final Path ROOT = FMLPaths.GAMEDIR.get().resolve("sleepium-cache").resolve("iris");
    private static final ThreadLocal<String> PENDING_GLSL = new ThreadLocal<>();
    private static Boolean binaries;
    private static String driver;
    public static volatile int glslHits, glslMisses, programHits, programMisses, programRefused;

    private IrisCaches() {
    }

    // ---- GLSL preprocessing

    /** at the start of JcppProcessor.glslPreprocessSource: the stored result, or null (then the key waits for {@link #glslDone}) */
    public static String glslBegin(String source, Iterable<?> defines) {
        String key;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            update(digest, source);
            for (Object define : defines) update(digest, String.valueOf(define));
            key = HexFormat.of().formatHex(digest.digest(), 0, 20);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        Path file = ROOT.resolve("glsl").resolve(key + ".z");
        try {
            if (Files.isRegularFile(file)) {
                String stored = inflate(Files.readAllBytes(file));
                if (stored != null) {
                    glslHits++;
                    PENDING_GLSL.remove();
                    return stored;
                }
            }
        } catch (IOException e) {
            // an unreadable file is a miss: the result is computed and the file written again
        }
        glslMisses++;
        PENDING_GLSL.set(key);
        return null;
    }

    /** at the return of JcppProcessor.glslPreprocessSource */
    public static void glslDone(String result) {
        String key = PENDING_GLSL.get();
        if (key == null || result == null) return;
        PENDING_GLSL.remove();
        byte[] packed = deflate(result);
        write(ROOT.resolve("glsl").resolve(key + ".z"), packed);
    }

    // ---- program binaries (Emberlens' ProgramBuilder.begin / beginCompute)

    private static boolean binaries() {
        Boolean b = binaries;
        if (b == null) {
            var caps = GL.getCapabilities();
            b = (caps.OpenGL41 || caps.GL_ARB_get_program_binary) && GL11.glGetInteger(GL41.GL_NUM_PROGRAM_BINARY_FORMATS) > 0;
            if (b) {
                driver = GL11.glGetString(GL11.GL_VENDOR) + '\n' + GL11.glGetString(GL11.GL_RENDERER) + '\n'
                        + GL11.glGetString(GL11.GL_VERSION) + '\n' + GL11.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION);
            }
            binaries = b;
        }
        return b;
    }

    /** every program created is asked to keep a retrievable binary: some drivers only do when told before the link */
    public static void retrievable(int program) {
        if (program != 0 && binaries()) GL41.glProgramParameteri(program, RETRIEVABLE_HINT, GL11.GL_TRUE);
    }

    private static String programKey(String name, String... sources) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            update(digest, driver);
            update(digest, name);
            for (String s : sources) update(digest, s == null ? "\0" : s);
            return HexFormat.of().formatHex(digest.digest(), 0, 20);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * a program loaded from its stored binary in place of compiling and linking its shaders: the GL program id, or 0
     * (no file, or the driver refused it: the shader mod compiles as before)
     */
    public static int programRestore(String name, String... sources) {
        if (!binaries()) return 0;
        Path file = ROOT.resolve("programs").resolve(programKey(name, sources) + ".bin");
        byte[] stored;
        try {
            if (!Files.isRegularFile(file)) {
                programMisses++;
                return 0;
            }
            stored = Files.readAllBytes(file);
        } catch (IOException e) {
            programMisses++;
            return 0;
        }
        if (stored.length <= 4) return refuse(file, 0);
        int program = GL20.glCreateProgram();
        ByteBuffer binary = MemoryUtil.memAlloc(stored.length - 4);
        try {
            binary.put(stored, 4, stored.length - 4).flip();
            GL41.glProgramBinary(program, ByteBuffer.wrap(stored).getInt(0), binary);
        } finally {
            MemoryUtil.memFree(binary);
        }
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0) {
            GL11.glGetError();   // a driver that refuses a binary may flag it
            return refuse(file, program);
        }
        programHits++;
        return program;
    }

    private static int refuse(Path file, int program) {
        programRefused++;
        if (program != 0) GL20.glDeleteProgram(program);
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // stays; refused again and replaced by the store of the next link
        }
        return 0;
    }

    /** a program the shader mod just linked: its binary stored (read here, written by a background thread) */
    public static void programStore(int program, String name, String... sources) {
        if (program == 0 || !binaries() || GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0) return;
        int size = GL20.glGetProgrami(program, GL41.GL_PROGRAM_BINARY_LENGTH);
        if (size <= 0 || size > 64 << 20) return;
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
        write(ROOT.resolve("programs").resolve(programKey(name, sources) + ".bin"), stored);
    }

    // ---- Emberlens' ProgramBuilder, built around a program that already exists

    private static final Constructor<?> BUILDER;
    private static final Field BUILDER_PROGRAM;

    static {
        Constructor<?> c = null;
        Field f = null;
        try {
            Class<?> type = Class.forName("net.irisshaders.iris.gl.program.ProgramBuilder");
            c = type.getDeclaredConstructor(String.class, int.class, ImmutableSet.class);
            c.setAccessible(true);
            f = type.getDeclaredField("program");
            f.setAccessible(true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            c = null;
            f = null;
        }
        BUILDER = c;
        BUILDER_PROGRAM = f;
    }

    /** whether the builder can be made and read here (the shader mod's own ProgramBuilder has the expected shape) */
    public static boolean builderKnown() {
        return BUILDER != null && BUILDER_PROGRAM != null;
    }

    public static Object builderFor(String name, int program, ImmutableSet<Integer> reserved) {
        try {
            return BUILDER.newInstance(name, program, reserved);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Emberlens ProgramBuilder: " + e, e);
        }
    }

    public static int programOf(Object builder) {
        try {
            return BUILDER_PROGRAM.getInt(builder);
        } catch (IllegalAccessException | RuntimeException e) {
            return 0;
        }
    }

    // ---- files

    private static void update(MessageDigest digest, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(4).putInt(0, bytes.length));
        digest.update(bytes);
    }

    private static byte[] deflate(String text) {
        byte[] raw = text.getBytes(StandardCharsets.UTF_8);
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        try {
            deflater.setInput(raw);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(64, raw.length / 4));
            byte[] chunk = new byte[16384];
            ByteBuffer.wrap(chunk).putInt(0, raw.length);   // the plain length first, for the reader's buffer
            out.write(chunk, 0, 4);
            while (!deflater.finished()) out.write(chunk, 0, deflater.deflate(chunk));
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private static String inflate(byte[] packed) {
        if (packed.length <= 4) return null;
        int length = ByteBuffer.wrap(packed).getInt(0);
        if (length < 0) return null;
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(packed, 4, packed.length - 4);
            byte[] raw = new byte[length];
            int done = 0;
            while (done < length) {
                int n = inflater.inflate(raw, done, length - done);
                if (n == 0 && (inflater.finished() || inflater.needsInput() || inflater.needsDictionary())) break;
                done += n;
            }
            return done == length ? new String(raw, StandardCharsets.UTF_8) : null;
        } catch (DataFormatException e) {
            return null;
        } finally {
            inflater.end();
        }
    }

    private static void write(Path file, byte[] bytes) {
        Util.ioPool().execute(() -> {
            try {
                Files.createDirectories(file.getParent());
                Path part = Files.createTempFile(file.getParent(), "part", ".tmp");
                Files.write(part, bytes);
                Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                System.out.println("[sleep/opt] iris cache not written: " + e);
            }
        });
    }
}
