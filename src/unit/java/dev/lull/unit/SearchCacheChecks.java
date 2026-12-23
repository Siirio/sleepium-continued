package dev.lull.unit;

import dev.lull.optsupport.SearchIndexCache;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.searchtree.SuffixArray;

/**
 * The search index cache against vanilla's own SuffixArray class: the stored order, restored into a fresh array, leaves
 * exactly the lists vanilla's sort leaves, and every search answers the same. Corpora: random strings (also duplicates,
 * empty strings, non-ASCII, and a set so short that vanilla's sort loop never runs) and, with
 * -Dsleepium.searchcorpus=&lt;folder with names.txt and tips.txt&gt;, the pack's own language-file strings.
 */
public final class SearchCacheChecks {
    private SearchCacheChecks() {}

    public static void main(String[] args) throws Exception {
        run();
        System.out.println("search cache checks passed");
    }

    public static void run() {
        try {
            Path folder = Files.createTempDirectory("sleepium-search-check");
            try {
                SearchIndexCache.useDirectory(folder);
                Random random = new Random(20261222L);
                one("random strings", randomStrings(random, 9000, 24, 60, true), random, folder);
                one("duplicates and empties", duplicates(random), random, folder);
                one("two-character strings (the sort loop never runs)", twoCharacter(random), random, folder);
                one("one long line", List.of("x".repeat(60_000)), random, folder);
                String corpus = System.getProperty("sleepium.searchcorpus");
                if (corpus != null)
                    for (String name : new String[] {"names", "tips"}) {
                        Path file = Path.of(corpus, name + ".txt");
                        if (Files.isRegularFile(file)) one("the pack's " + name, Files.readAllLines(file), random, folder);
                    }
                tooSmall(random);
                damaged(random, folder);
            } finally {
                try (var files = Files.list(folder)) {
                    for (Path f : files.toList()) Files.deleteIfExists(f);
                }
                Files.deleteIfExists(folder);
            }
        } catch (Exception e) {
            throw new AssertionError("search cache check failed", e);
        }
    }

    private static List<String> randomStrings(Random random, int count, int minLength, int maxLength, boolean wide) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int length = minLength + random.nextInt(maxLength - minLength + 1);
            StringBuilder s = new StringBuilder();
            for (int j = 0; j < length; j++) s.append(wide && random.nextInt(9) == 0 ? (char) (0x400 + random.nextInt(60)) : (char) ('a' + random.nextInt(wide ? 6 : 26)));
            out.add(s.toString());
        }
        return out;
    }

    private static List<String> duplicates(Random random) {
        List<String> base = randomStrings(random, 300, 3, 40, false);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 4000; i++) out.add(i % 17 == 0 ? "" : base.get(random.nextInt(base.size())));
        return out;
    }

    private static List<String> twoCharacter(Random random) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 20_000; i++) out.add("" + (char) ('a' + random.nextInt(3)) + (char) ('a' + random.nextInt(3)));
        return out;
    }

    private static SuffixArray<Integer> build(List<String> strings) {
        SuffixArray<Integer> array = new SuffixArray<>();
        for (int i = 0; i < strings.size(); i++) array.add(i, strings.get(i));
        return array;
    }

    @SuppressWarnings("unchecked")
    private static <T> T get(SuffixArray<?> array, String field) throws ReflectiveOperationException {
        Field f = SuffixArray.class.getDeclaredField(field);
        f.setAccessible(true);
        return (T) f.get(array);
    }

    private static void set(SuffixArray<?> array, String field, Object value) throws ReflectiveOperationException {
        Field f = SuffixArray.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(array, value);
    }

    private static void one(String what, List<String> strings, Random random, Path folder) throws Exception {
        // 1: vanilla's sort of one array, and the same input given to the cache's first call (a miss), which keeps the order
        SuffixArray<Integer> vanilla = build(strings);
        SuffixArray<Integer> first = build(strings);
        IntList chars = get(first, "chars");
        IntList wordStarts = get(first, "wordStarts");
        IntList unsortedToT = new IntArrayList(get(first, "suffixToT", IntList.class));
        IntList unsortedOffsets = new IntArrayList(get(first, "offsets", IntList.class));
        int max = get(first, "maxStringLength");
        vanilla.generate();
        SearchIndexCache.Plan miss = SearchIndexCache.begin(chars, wordStarts, get(first, "suffixToT", IntList.class),
                get(first, "offsets", IntList.class), max);
        check(miss != null && miss.stored == null, what + ": no file yet, a miss");
        first.generate();
        SearchIndexCache.store(miss, wordStarts, get(first, "suffixToT", IntList.class), get(first, "offsets", IntList.class));
        SearchIndexCache.drain();
        check(sameLists(vanilla, first), what + ": two sorts of one input agree (the sort is deterministic)");

        // 2: a fresh array of the same input finds the file; the stored order restores exactly vanilla's lists
        SuffixArray<Integer> restored = build(strings);
        SearchIndexCache.Plan hit = SearchIndexCache.begin(get(restored, "chars", IntList.class), get(restored, "wordStarts", IntList.class),
                get(restored, "suffixToT", IntList.class), get(restored, "offsets", IntList.class), (Integer) get(restored, "maxStringLength"));
        check(hit != null && hit.stored != null, what + ": the same input finds its file");
        IntArrayList toT = new IntArrayList(), offsets = new IntArrayList();
        SearchIndexCache.apply(hit.stored, get(restored, "suffixToT", IntList.class), get(restored, "offsets", IntList.class), toT, offsets);
        check(toT.equals(get(vanilla, "suffixToT", IntList.class)), what + ": suffixToT equals vanilla's, value for value");
        check(offsets.equals(get(vanilla, "offsets", IntList.class)), what + ": offsets equals vanilla's, value for value");
        check(SearchIndexCache.same(hit, unsortedToT, unsortedOffsets, get(vanilla, "suffixToT", IntList.class), get(vanilla, "offsets", IntList.class)),
                what + ": the verify comparison accepts it");
        check(Arrays_equals(SearchIndexCache.orderOf(wordStarts, get(vanilla, "suffixToT", IntList.class), get(vanilla, "offsets", IntList.class)), hit.stored),
                what + ": the order read back from vanilla's lists is the stored one");
        set(restored, "suffixToT", toT);
        set(restored, "offsets", offsets);

        // 3: every search answers the same (substrings of the strings, and strings that are in none)
        List<String> queries = new ArrayList<>();
        for (int i = 0; i < 3000 && !strings.isEmpty(); i++) {
            String s = strings.get(random.nextInt(strings.size()));
            if (s.isEmpty()) continue;
            int a = random.nextInt(s.length());
            queries.add(s.substring(a, Math.min(s.length(), a + 1 + random.nextInt(6))));
        }
        queries.add("zzzzzzz");
        queries.add("\u0000");
        for (String q : queries) check(vanilla.search(q).equals(restored.search(q)), what + ": search \"" + q + "\" answers the same");

        // 4: a different input is another key
        List<String> other = new ArrayList<>(strings);
        other.set(0, other.get(0) + "!");
        SuffixArray<Integer> changed = build(other);
        SearchIndexCache.Plan miss2 = SearchIndexCache.begin(get(changed, "chars", IntList.class), get(changed, "wordStarts", IntList.class),
                get(changed, "suffixToT", IntList.class), get(changed, "offsets", IntList.class), (Integer) get(changed, "maxStringLength"));
        check(miss2 == null || miss2.stored == null, what + ": one character changed, no file");
    }

    private static <T> T get(SuffixArray<?> array, String field, Class<T> type) throws ReflectiveOperationException {
        return type.cast(get(array, field));
    }

    private static boolean Arrays_equals(int[] a, int[] b) {
        return java.util.Arrays.equals(a, b);
    }

    private static boolean sameLists(SuffixArray<?> a, SuffixArray<?> b) throws ReflectiveOperationException {
        return get(a, "suffixToT", IntList.class).equals(get(b, "suffixToT", IntList.class))
                && get(a, "offsets", IntList.class).equals(get(b, "offsets", IntList.class));
    }

    private static void tooSmall(Random random) throws ReflectiveOperationException {
        SuffixArray<Integer> small = build(randomStrings(random, 20, 5, 10, false));
        check(SearchIndexCache.begin(get(small, "chars", IntList.class), get(small, "wordStarts", IntList.class),
                get(small, "suffixToT", IntList.class), get(small, "offsets", IntList.class), 10) == null, "a small array is left to vanilla");
    }

    private static void damaged(Random random, Path folder) throws Exception {
        List<String> strings = randomStrings(random, 3000, 20, 30, false);
        SuffixArray<Integer> a = build(strings);
        SearchIndexCache.Plan plan = SearchIndexCache.begin(get(a, "chars", IntList.class), get(a, "wordStarts", IntList.class),
                get(a, "suffixToT", IntList.class), get(a, "offsets", IntList.class), (Integer) get(a, "maxStringLength"));
        a.generate();
        SearchIndexCache.store(plan, get(a, "wordStarts", IntList.class), get(a, "suffixToT", IntList.class), get(a, "offsets", IntList.class));
        SearchIndexCache.drain();
        Path file = folder.resolve(SearchIndexCache.keyOf(plan) + ".sa");
        check(Files.isRegularFile(file), "damaged: the file is there");
        byte[] bytes = Files.readAllBytes(file);
        bytes[bytes.length / 2] ^= 1;
        Files.write(file, bytes);
        SuffixArray<Integer> b = build(strings);
        SearchIndexCache.Plan again = SearchIndexCache.begin(get(b, "chars", IntList.class), get(b, "wordStarts", IntList.class),
                get(b, "suffixToT", IntList.class), get(b, "offsets", IntList.class), (Integer) get(b, "maxStringLength"));
        check(again != null && again.stored == null, "damaged: a flipped bit is refused");
        check(!Files.exists(file), "damaged: the bad file is deleted");
    }

    private static void check(boolean passed, String claim) {
        if (!passed) throw new AssertionError("search cache check failed: " + claim);
    }
}
