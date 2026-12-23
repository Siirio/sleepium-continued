package dev.lull.optsupport;

import dev.lull.startup.StartupMarks;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.CRC32;

/**
 * The sorted order of vanilla's {@code SuffixArray.generate()} kept on disk, named by a hash of what the sort was given.
 *
 * <p>EMI bakes its search into four suffix arrays (names, tooltips, mods, aliases) at every world join, and vanilla's
 * creative search builds its own: {@code generate()} sorts every suffix of every string by repeated doubling, about 3
 * microseconds per character (measured offline on the pack's own language files: 0.56 s for 392k characters of names,
 * 1.4 s for 456k characters of tooltip-like lines, the same per character at three times the size), so the 7.5 s of
 * EMI's "Baking search" at world join is mostly this sort.
 *
 * <p>{@code generate()} is a pure function of the characters added: it reads {@code chars} and {@code maxStringLength},
 * and its two lists {@code suffixToT} and {@code offsets} are set by {@code add()} to "word of this position" and "offset
 * in the word". Its output is those two lists permuted by the sorted order. The permutation is stored (position in the
 * unsorted lists, one int per character); the key is SHA-256 of the whole input, so a file is read back only for the
 * same characters in the same words. A changed mod, language, config or resource pack makes other strings, hence another
 * key: nothing here has to know why the strings changed. Nothing is approximated: the same list objects of the same
 * values come out, and {@code -Dlab.startup.searchcache.verify=true} runs the sort as well and compares every value.
 */
public final class SearchIndexCache {
    /** below this many characters the sort takes less than about 0.15 s: not worth a file */
    public static final int MIN_CHARS = 50_000;
    private static final int MAGIC = 0x534C5341;   // "SLSA"
    private static final int VERSION = 1;
    private static final int HEADER = 16;
    private static final long MAX_BYTES = 192L << 20;

    public static final AtomicInteger HITS = new AtomicInteger(), MISSES = new AtomicInteger(), WRITTEN = new AtomicInteger(),
            REFUSED = new AtomicInteger(), MISMATCHES = new AtomicInteger();
    private static volatile Path directory;
    private static volatile boolean failed;
    private static ExecutorService writer;

    private SearchIndexCache() {}

    /** where the files go; set by tests, otherwise the game directory's sleepium-cache/search */
    public static void useDirectory(Path path) {
        directory = path;
        failed = false;
    }

    private static Path directory() throws IOException {
        Path d = directory;
        if (d == null) {
            d = net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get().resolve("sleepium-cache").resolve("search");
            directory = d;
        }
        Files.createDirectories(d);
        return d;
    }

    /** what one call of generate() works with */
    public static final class Plan {
        final String key;
        final int chars;
        /** the stored order read for this key (null: none) */
        public final int[] stored;
        final long began = System.nanoTime();

        Plan(String key, int chars, int[] stored) {
            this.key = key;
            this.chars = chars;
            this.stored = stored;
        }
    }

    /** the chars one generate() will sort, hashed; the plan holds the stored order when a valid file is there. Null: not applicable. */
    public static Plan begin(IntList chars, IntList wordStarts, IntList suffixToT, IntList offsets, int maxStringLength) {
        try {
            if (failed || !(chars instanceof IntArrayList list) || chars.size() < MIN_CHARS) return null;
            int n = chars.size();
            // the initial lists add() makes: one entry per character, in step with the characters
            if (suffixToT.size() != n || offsets.size() != n || wordStarts.isEmpty()) return null;
            String key = key(list, wordStarts, maxStringLength);
            int[] stored = read(directory().resolve(key + ".sa"), n);
            return new Plan(key, n, stored);
        } catch (IOException | RuntimeException | Error unavailable) {
            fail("begin", unavailable);
            return null;
        }
    }

    static String key(IntArrayList chars, IntList wordStarts, int maxStringLength) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            ByteBuffer head = ByteBuffer.allocate(24);
            head.putInt(VERSION).putInt(chars.size()).putInt(wordStarts.size()).putInt(maxStringLength);
            digest.update(head.array(), 0, 16);
            int[] words = wordStarts instanceof IntArrayList w ? w.elements() : wordStarts.toIntArray();
            update(digest, words, wordStarts.size());
            update(digest, chars.elements(), chars.size());
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void update(MessageDigest digest, int[] values, int count) {
        byte[] block = new byte[1 << 16];
        ByteBuffer view = ByteBuffer.wrap(block);
        for (int from = 0; from < count; from += block.length / 4) {
            int n = Math.min(block.length / 4, count - from);
            view.clear();
            view.asIntBuffer().put(values, from, n);
            digest.update(block, 0, n * 4);
        }
    }

    /** the file's order, or null for none, a wrong size or a damaged file (which is deleted) */
    private static int[] read(Path file, int n) {
        try {
            if (!Files.isRegularFile(file)) return null;
            byte[] bytes = Files.readAllBytes(file);
            ByteBuffer in = ByteBuffer.wrap(bytes);
            if (bytes.length != HEADER + 4L * n || in.getInt() != MAGIC || in.getInt() != VERSION || in.getInt() != n) return drop(file);
            int crc = in.getInt();
            CRC32 sum = new CRC32();
            sum.update(bytes, HEADER, bytes.length - HEADER);
            if ((int) sum.getValue() != crc) return drop(file);
            int[] order = new int[n];
            in.asIntBuffer().get(order);
            for (int position : order) if (position < 0 || position >= n) return drop(file);
            return order;
        } catch (IOException | RuntimeException unreadable) {
            return drop(file);
        }
    }

    private static int[] drop(Path file) {
        REFUSED.incrementAndGet();
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
        }
        return null;
    }

    /**
     * What the sort leaves in {@code suffixToT} and {@code offsets}, as vanilla's own last loop makes them from the order
     * {@code order}: entry k is the pair of position order[k] in the unsorted lists.
     */
    public static void apply(int[] order, IntList unsortedToT, IntList unsortedOffsets, IntArrayList toT, IntArrayList offsets) {
        for (int position : order) {
            toT.add(unsortedToT.getInt(position));
            offsets.add(unsortedOffsets.getInt(position));
        }
    }

    /**
     * The order a finished sort has, read back from its two lists: the pair (word, offset) of entry k names its position
     * in the unsorted lists, {@code wordStarts[word] + offset} (also when the sort left every entry at position 0).
     */
    public static int[] orderOf(IntList wordStarts, IntList sortedToT, IntList sortedOffsets) {
        int[] order = new int[sortedToT.size()];
        for (int k = 0; k < order.length; k++) order[k] = wordStarts.getInt(sortedToT.getInt(k)) + sortedOffsets.getInt(k);
        return order;
    }

    /** the sort ran: keep its order under the key (on a writer thread) */
    public static void store(Plan plan, IntList wordStarts, IntList sortedToT, IntList sortedOffsets) {
        try {
            if (plan.stored != null) return;
            int[] order = orderOf(wordStarts, sortedToT, sortedOffsets);
            Path file = directory().resolve(plan.key + ".sa");
            synchronized (SearchIndexCache.class) {
                if (writer == null) writer = Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "sleepium-search-cache-writer");
                    t.setDaemon(true);
                    return t;
                });
            }
            writer.execute(() -> write(file, order));
        } catch (IOException | RuntimeException | Error unavailable) {
            fail("store", unavailable);
        }
    }

    private static void write(Path file, int[] order) {
        try {
            byte[] bytes = new byte[HEADER + 4 * order.length];
            ByteBuffer out = ByteBuffer.wrap(bytes);
            out.putInt(MAGIC).putInt(VERSION).putInt(order.length).putInt(0);
            out.asIntBuffer().put(order);
            CRC32 sum = new CRC32();
            sum.update(bytes, HEADER, bytes.length - HEADER);
            out.putInt(12, (int) sum.getValue());
            Path part = Files.createTempFile(file.getParent(), "part", ".tmp");
            Files.write(part, bytes);
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
            WRITTEN.incrementAndGet();
            prune(file);
        } catch (IOException | RuntimeException e) {
            fail("write", e);
        }
    }

    /** the oldest files go first when the folder holds more than MAX_BYTES (the file just written stays) */
    private static void prune(Path keep) throws IOException {
        List<Path> files = new ArrayList<>();
        try (var list = Files.list(keep.getParent())) {
            list.filter(f -> f.getFileName().toString().endsWith(".sa")).forEach(files::add);
        }
        long total = 0;
        for (Path f : files) total += Files.size(f);
        files.sort(Comparator.comparingLong(f -> {
            try {
                return Files.getLastModifiedTime(f).toMillis();
            } catch (IOException e) {
                return 0L;
            }
        }));
        for (Path f : files) {
            if (total <= MAX_BYTES) break;
            if (f.equals(keep)) continue;
            total -= Files.size(f);
            Files.deleteIfExists(f);
        }
    }

    /** verify mode: the sort ran too; true when it left exactly what the stored order gives */
    public static boolean same(Plan plan, IntList unsortedToT, IntList unsortedOffsets, IntList sortedToT, IntList sortedOffsets) {
        int n = sortedToT.size();
        if (plan.stored == null || n != plan.stored.length || sortedOffsets.size() != n) return false;
        for (int k = 0; k < n; k++) {
            int position = plan.stored[k];
            if (sortedToT.getInt(k) != unsortedToT.getInt(position) || sortedOffsets.getInt(k) != unsortedOffsets.getInt(position))
                return false;
        }
        return true;
    }

    /** the key of a plan (tests) */
    public static String keyOf(Plan plan) {
        return plan.key;
    }

    /** waits until the files handed to the writer are on disk (tests) */
    public static void drain() throws InterruptedException, java.util.concurrent.ExecutionException {
        ExecutorService w;
        synchronized (SearchIndexCache.class) {
            w = writer;
        }
        if (w != null) w.submit(() -> {}).get();
    }

    public static boolean verifying() {
        return Boolean.getBoolean("lab.startup.searchcache.verify");
    }

    /** a line of the start's log for one sort */
    public static void log(Plan plan, String what) {
        StartupMarks.line("search index cache: " + plan.chars + " characters " + what + " (key " + plan.key.substring(0, 12) + ")");
    }

    private static void fail(String where, Throwable t) {
        if (failed) return;
        failed = true;   // off for the rest of the run: every sort is vanilla's
        System.out.println("[sleep/startup] search index cache off (" + where + "): " + t);
    }
}
