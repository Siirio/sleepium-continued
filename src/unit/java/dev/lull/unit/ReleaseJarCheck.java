package dev.lull.unit;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * The release jar stands on its own: no class in it names a class of ours it does not have (release-exclude.txt), by
 * type or by a string, and every mixin config of its manifest lists classes that are in it. Arguments: the jar, the
 * compiled classes of the main source set.
 */
public final class ReleaseJarCheck {
    /** the one name looked up on purpose: absent in the release jar, caught by SleepMod */
    private static final String OPTIONAL = "dev/lull/DiagTools";

    public static void main(String[] args) throws IOException {
        List<String> problems = new ArrayList<>();
        try (JarFile jar = new JarFile(args[0])) {
            Set<String> inJar = new HashSet<>();
            jar.stream().map(e -> e.getName()).filter(n -> n.endsWith(".class")).forEach(n -> inJar.add(n.substring(0, n.length() - 6)));
            Set<String> leftOut = new HashSet<>();
            Path classes = Path.of(args[1]);
            try (Stream<Path> files = Files.walk(classes)) {
                files.filter(p -> p.toString().endsWith(".class")).forEach(p -> {
                    String n = classes.relativize(p).toString().replace('\\', '/');
                    n = n.substring(0, n.length() - 6);
                    if (!inJar.contains(n)) leftOut.add(n);
                });
            }
            for (String name : new TreeSet<>(inJar)) {
                if (!ours(name)) continue;
                try (InputStream in = jar.getInputStream(jar.getEntry(name + ".class"))) {
                    Set<String> types = new TreeSet<>();
                    Set<String> strings = new TreeSet<>();
                    new ClassReader(in.readAllBytes()).accept(new ClassRemapper(new ClassWriter(0), new Remapper() {
                        @Override public String map(String internalName) {
                            types.add(internalName);
                            return internalName;
                        }

                        @Override public Object mapValue(Object value) {
                            if (value instanceof String s) strings.add(s.replace('.', '/'));
                            return super.mapValue(value);
                        }
                    }), 0);
                    for (String t : types) if (ours(t) && !inJar.contains(t)) problems.add(name + " uses " + t);
                    for (String s : strings) if (leftOut.contains(s) && !s.equals(OPTIONAL)) problems.add(name + " names \"" + s + "\"");
                }
            }
            checkConfigs(jar, inJar, problems);
            System.out.println("release jar: " + inJar.size() + " classes, " + leftOut.size() + " left out, " + problems.size() + " problem(s)");
        }
        problems.forEach(p -> System.out.println("  " + p));
        if (!problems.isEmpty()) System.exit(1);
    }

    private static boolean ours(String name) {
        return name.startsWith("dev/lull/") || name.startsWith("dev/lab/") || name.startsWith("dev/compatprobe/") || name.startsWith("testmods/");
    }

    private static void checkConfigs(JarFile jar, Set<String> inJar, List<String> problems) throws IOException {
        for (String config : jar.getManifest().getMainAttributes().getValue("MixinConfigs").split(",")) {
            var entry = jar.getEntry(config);
            if (entry == null) {
                problems.add("manifest names " + config + ", which is not in the jar");
                continue;
            }
            String json;
            try (InputStream in = jar.getInputStream(entry)) {
                json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            var root = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            String folder = root.get("package").getAsString().replace('.', '/');
            if (root.has("plugin") && !inJar.contains(root.get("plugin").getAsString().replace('.', '/')))
                problems.add(config + ": plugin " + root.get("plugin").getAsString() + " is missing");
            for (String side : new String[] {"mixins", "client", "server"}) {
                if (!root.has(side)) continue;
                for (var m : root.getAsJsonArray(side)) {
                    String name = folder + "/" + Pattern.compile(".", Pattern.LITERAL).matcher(m.getAsString()).replaceAll("/");
                    if (!inJar.contains(name)) problems.add(config + " lists " + name + ", which is not in the jar");
                }
            }
        }
    }
}
