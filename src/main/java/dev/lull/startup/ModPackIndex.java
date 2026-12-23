package dev.lull.startup;

import com.google.common.base.Joiner;
import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.FileUtil;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.resources.IoSupplier;

/**
 * The folders of mod jars, each listed once and kept: a lookup in a mod's resource pack is answered from them instead of
 * asking the jar (whose file system throws an exception for every file the mod does not have), and a listing walks them
 * instead of the jar. The same answers and the same files in the same order.
 *
 * <p>Only for a file system whose content cannot change while the game runs: nothing is ever read again.
 */
public final class ModPackIndex {
    private static final Map<FileSystem, Node> ROOTS = new ConcurrentHashMap<>();
    private static final Joiner SLASHES = Joiner.on('/');

    private ModPackIndex() {}

    /** a mounted mod jar (Forge's read-only union file system), not a folder on disk */
    public static boolean covers(Path path) {
        return "union".equals(path.getFileSystem().provider().getScheme());
    }

    /** {@link Files#exists} of a path in an unchanging file system */
    public static boolean exists(Path path) {
        Objects.requireNonNull(path, "path");
        Path absolute = path.toAbsolutePath();
        for (Path name : absolute) {
            String text = name.toString();
            // only the file system knows what a path with these means
            if (text.equals(".") || text.equals("..")) return Files.exists(path);
        }
        try {
            return find(absolute) != null;
        } catch (IOException | DirectoryIteratorException e) {
            return Files.exists(path);
        }
    }

    /** {@link PathPackResources#listPath} of a path in an unchanging file system */
    public static void list(String namespace, Path namespacePath, List<String> parts, PackResources.ResourceOutput output) {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(namespacePath, "namespacePath");
        Objects.requireNonNull(parts, "parts");
        Objects.requireNonNull(output, "output");
        Path start = FileUtil.resolvePath(namespacePath, parts);
        Node node;
        try {
            node = find(start.toAbsolutePath());
            if (node != null) node.load();
        } catch (IOException | DirectoryIteratorException e) {
            PathPackResources.listPath(namespace, namespacePath, parts, output);
            return;
        }
        if (node != null) emit(node, start, namespace, namespacePath, output);
    }

    private static Node find(Path absolute) throws IOException {
        Node node = ROOTS.computeIfAbsent(absolute.getFileSystem(), fileSystem -> new Node(absolute.getRoot()));
        for (Path name : absolute) {
            if (node == Node.FILE) return null;
            node = node.children().get(name.toString());
            if (node == null) return null;
        }
        return node;
    }

    private static void emit(Node node, Path path, String namespace, Path namespacePath, PackResources.ResourceOutput output) {
        if (node != Node.FILE) {
            node.children.forEach((name, child) ->
                    emit(child, child == Node.FILE ? path.resolve(name) : child.folder, namespace, namespacePath, output));
            return;
        }
        String relative = SLASHES.join(namespacePath.relativize(path));
        ResourceLocation location = ResourceLocation.tryBuild(namespace, relative);
        if (location == null) {
            Util.logAndPauseIfInIde(String.format(Locale.ROOT, "Invalid path in pack: %s:%s, ignoring", namespace, relative));
        } else {
            output.accept(location, IoSupplier.create(path));
        }
    }

    /** a folder (listed on first use, its children in the file system's order) or {@link #FILE} */
    private static final class Node {
        static final Node FILE = new Node(null);

        final Path folder;
        volatile Map<String, Node> children;

        Node(Path folder) {
            this.folder = folder;
        }

        /** two threads may list one folder at once: they find the same, and one result is kept */
        Map<String, Node> children() throws IOException {
            Map<String, Node> known = children;
            if (known != null) return known;
            Map<String, Node> listed = new LinkedHashMap<>();
            try (DirectoryStream<Path> entries = Files.newDirectoryStream(folder)) {
                for (Path entry : entries) {
                    listed.put(entry.getFileName().toString(), Files.isDirectory(entry) ? new Node(entry) : FILE);
                }
            }
            children = listed;
            return listed;
        }

        /** lists everything below, so that a listing never fails half way */
        void load() throws IOException {
            if (this == FILE) return;
            for (Node child : children().values()) child.load();
        }
    }
}
