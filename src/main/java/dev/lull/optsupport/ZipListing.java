package dev.lull.optsupport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A resource pack zip's entries, read once and grouped by directory. Vanilla walks every entry of the zip for each
 * listing it is asked for; from here it walks only the entries that can match, in the order the zip holds them (also two
 * entries of one name), so its own filtering gives the same answers.
 */
public final class ZipListing {
    private static final Map<ZipFile, ZipListing> OF = Collections.synchronizedMap(new WeakHashMap<>());
    /** packs indexed, entries read into the indexes, listings answered from them (the start's summary) */
    public static final java.util.concurrent.atomic.LongAdder PACKS = new java.util.concurrent.atomic.LongAdder(),
            ENTRIES = new java.util.concurrent.atomic.LongAdder(), ANSWERS = new java.util.concurrent.atomic.LongAdder();

    /** "assets/<namespace>/<directory>/" -> the entries below it, in zip order */
    private final Map<String, List<ZipEntry>> byDirectory = new HashMap<>();
    /** the first entry of each "top folder, namespace" pair: all that a namespace listing needs to see */
    private final List<ZipEntry> namespaceHeads = new ArrayList<>();

    private ZipListing(Enumeration<? extends ZipEntry> entries) {
        Set<String> seen = new HashSet<>();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            ENTRIES.increment();
            String name = entry.getName();
            String directory = directoryOf(name);
            if (directory != null) byDirectory.computeIfAbsent(directory, k -> new ArrayList<>()).add(entry);
            String namespace = namespaceOf(name);
            if (namespace != null && seen.add(namespace)) namespaceHeads.add(entry);
        }
    }

    /** The listing of this open zip, made on first use; a pack that is reopened is a new ZipFile and is read again. */
    public static ZipListing of(ZipFile zip, Supplier<Enumeration<? extends ZipEntry>> entries) {
        ZipListing known = OF.get(zip);
        if (known != null) return known;
        ZipListing made = new ZipListing(entries.get());   // outside the lock: packs are listed on several threads
        ZipListing first = OF.putIfAbsent(zip, made);
        if (first == null) PACKS.increment();
        return first != null ? first : made;
    }

    /** Every entry whose name can start with {@code prefix} ("type/namespace/path/"), in zip order. */
    public Enumeration<ZipEntry> under(String prefix) {
        ANSWERS.increment();
        String directory = directoryOf(prefix);
        return Collections.enumeration(directory == null ? List.of() : byDirectory.getOrDefault(directory, List.of()));
    }

    public Enumeration<ZipEntry> namespaceHeads() {
        ANSWERS.increment();
        return Collections.enumeration(namespaceHeads);
    }

    /** the name up to and including its third slash, or null when it has fewer */
    private static String directoryOf(String name) {
        int slash = -1;
        for (int i = 0; i < 3; i++) {
            slash = name.indexOf('/', slash + 1);
            if (slash < 0) return null;
        }
        return name.substring(0, slash + 1);
    }

    /**
     * "top/namespace" as vanilla splits a name (empty parts dropped), for names that start with "top/"; null for names no
     * namespace listing takes.
     */
    private static String namespaceOf(String name) {
        int end = name.indexOf('/');
        if (end <= 0) return null;
        int from = end;
        while (from < name.length() && name.charAt(from) == '/') from++;
        if (from == name.length()) return null;
        int to = name.indexOf('/', from);
        return name.substring(0, end) + '/' + name.substring(from, to < 0 ? name.length() : to);
    }
}
