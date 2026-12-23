package dev.lull.nat;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.Random;
import sun.misc.Unsafe;

/**
 * Developer check, not in the jar: the Rust frame blend against the mods' own Java formula, bit for bit, on random
 * sheets. After `gradlew packNatives compileJava`: javac -d DIR -cp build/classes/java/main this file, then
 * java -cp "DIR;build/classes/java/main" dev.lull.nat.BlendExact (path to sleepium_native.dll).
 */
public final class BlendExact {
    private BlendExact() {}

    /** GeckoLib's interpolate and KnightLib's mix */
    private static int mix(double mix, int a, int b) {
        return (int) (mix * a + (1.0 - mix) * b);
    }

    private static int reference(int a, int b, double mix) {
        return a & 0xFF000000 | mix(mix, a >> 16 & 255, b >> 16 & 255) << 16
                | mix(mix, a >> 8 & 255, b >> 8 & 255) << 8 | mix(mix, a & 255, b & 255);
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0) System.load(Path.of(args[0]).toAbsolutePath().toString());
        Field field = Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        Unsafe memory = (Unsafe) field.get(null);
        Random random = new Random(12);
        long pixels = 0;
        for (int round = 0; round < 20_000; round++) {
            int w = 1 + random.nextInt(70), h = 1 + random.nextInt(20);
            int sw = w * (1 + random.nextInt(4)), sh = h * (1 + random.nextInt(4));
            int ax = w * random.nextInt(sw / w), ay = h * random.nextInt(sh / h);
            int bx = w * random.nextInt(sw / w), by = h * random.nextInt(sh / h);
            int time = 1 + random.nextInt(200);
            double weight = 1.0 - (double) random.nextInt(time) / (double) time;
            long sheet = memory.allocateMemory(4L * sw * sh), out = memory.allocateMemory(4L * w * h);
            for (int i = 0; i < sw * sh; i++) memory.putInt(sheet + 4L * i, random.nextInt());
            int status = Blend.frameRaw(out, sheet, Blend.pair(w, h), Blend.pair(sw, sh), Blend.pair(ax, ay),
                    Blend.pair(bx, by), weight);
            if (status != 0) throw new AssertionError("refused in round " + round);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int a = memory.getInt(sheet + 4L * ((ay + y) * sw + ax + x));
                    int b = memory.getInt(sheet + 4L * ((by + y) * sw + bx + x));
                    int got = memory.getInt(out + 4L * (y * w + x));
                    if (got != reference(a, b, weight)) throw new AssertionError("round " + round + " at " + x + "," + y);
                    pixels++;
                }
            }
            memory.freeMemory(sheet);
            memory.freeMemory(out);
        }
        System.out.println("blend exact: " + pixels + " pixels equal to the Java formula");
    }
}
