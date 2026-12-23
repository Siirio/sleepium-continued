import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.lull.merged.compat.core.RenderFixRules;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Runs the shipped decision (dev.lull.merged.compat.core.RenderFixRules, the code the game uses on baked quads) over the
 * models of the real jars and compares it with tools/render_fix_report.py. The corners are built the way FaceBakery
 * does for an element that is not rotated (positions / 16, FaceInfo order), the facing is the nearest direction of the
 * winding normal (FaceBakery.calculateFacing). Elements with a rotation other than angle 0 are skipped, as in the
 * report (the game itself also looks at rotated ones, so it can only gain more).
 *
 *   javac -d OUT -cp gson.jar src/.../RenderFixRules.java tools/RenderFixRulesCheck.java
 *   java -cp OUT;gson.jar RenderFixRulesCheck REPORT.json MODS_DIR VANILLA_JAR
 */
public class RenderFixRulesCheck {
    // FaceInfo corner order: per face, 4 corners of (x from/to, y from/to, z from/to), 0 = from, 1 = to
    static final Map<String, int[][]> CORNERS = Map.of(
        "down", new int[][]{{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}},
        "up", new int[][]{{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}},
        "north", new int[][]{{1, 1, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}},
        "south", new int[][]{{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}},
        "west", new int[][]{{0, 1, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}},
        "east", new int[][]{{1, 1, 1}, {1, 0, 1}, {1, 0, 0}, {1, 1, 0}});
    // Direction 3D data value order
    static final String[] NAMES = {"down", "up", "north", "south", "west", "east"};
    static final float[][] NORMALS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    static final Map<String, ZipFile> OWNER = new HashMap<>();
    static final Map<String, JsonObject> CACHE = new HashMap<>();
    static final java.util.Set<String> CONVERTED = new java.util.HashSet<>();

    public static void main(String[] args) throws IOException {
        JsonObject report = JsonParser.parseReader(Files.newBufferedReader(Path.of(args[0]), StandardCharsets.UTF_8)).getAsJsonObject();
        List<Path> jars = new ArrayList<>();
        try (var list = Files.list(Path.of(args[1]))) {
            list.filter(p -> p.toString().endsWith(".jar")).sorted().forEach(jars::add);
        }
        jars.add(Path.of(args[2]));
        for (Path jar : jars) {
            ZipFile zf = new ZipFile(jar.toFile());
            for (var e = zf.entries(); e.hasMoreElements(); ) {
                ZipEntry entry = e.nextElement();
                if (entry.getName().startsWith("assets/")) OWNER.putIfAbsent(entry.getName(), zf);
            }
        }
        Map<String, int[]> perMod = new TreeMap<>();
        int mismatches = 0;
        JsonObject models = report.getAsJsonObject("cullface_all");
        for (JsonElement converted : report.getAsJsonArray("translucent_to_cutout")) CONVERTED.add(converted.getAsJsonObject().get("model").getAsString());
        for (Map.Entry<String, JsonElement> entry : models.entrySet()) {
            String ref = entry.getKey();
            int expected = entry.getValue().getAsInt();
            int got = count(ref);
            int[] row = perMod.computeIfAbsent(ref.substring(0, ref.indexOf(':')), k -> new int[3]);
            row[0]++;
            row[1] += got;
            row[2] += expected;
            if (got != expected) {
                mismatches++;
                if (mismatches <= 20) System.out.println("MISMATCH " + ref + " java " + got + " report " + expected);
            }
        }
        System.out.printf("%-28s %8s %12s %12s%n", "mod", "models", "java faces", "report faces");
        long java = 0, py = 0;
        for (var e : perMod.entrySet()) {
            java += e.getValue()[1];
            py += e.getValue()[2];
        }
        perMod.entrySet().stream().sorted((a, b) -> b.getValue()[1] - a.getValue()[1]).limit(12)
            .forEach(e -> System.out.printf("%-28s %8d %12d %12d%n", e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2]));
        System.out.printf("%-28s %8d %12d %12d%n", "ALL (" + perMod.size() + " mods)", models.size(), java, py);
        System.out.println("models where Java and report differ: " + mismatches);
        System.exit(mismatches == 0 ? 0 : 1);
    }

    static JsonObject model(String ref) {
        int colon = ref.indexOf(':');
        String name = "assets/" + (colon < 0 ? "minecraft" : ref.substring(0, colon)) + "/models/" + ref.substring(colon + 1) + ".json";
        if (CACHE.containsKey(name)) return CACHE.get(name);
        JsonObject result = null;
        ZipFile zf = OWNER.get(name);
        if (zf != null) {
            try (InputStream in = zf.getInputStream(zf.getEntry(name))) {
                JsonElement parsed = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                if (parsed.isJsonObject()) result = parsed.getAsJsonObject();
            } catch (Exception ignored) {
            }
        }
        CACHE.put(name, result);
        return result;
    }

    static int count(String ref) {
        JsonArray elements = null;
        String current = ref, hint = null;
        for (int i = 0; i < 32 && current != null; i++) {
            JsonObject m = model(current);
            if (m == null) break;
            if (hint == null && m.has("render_type")) hint = m.get("render_type").getAsString();
            if (m.has("elements") && m.getAsJsonArray("elements").size() > 0) {
                elements = m.getAsJsonArray("elements");
                break;
            }
            current = m.has("parent") ? m.get("parent").getAsString() : null;
        }
        if (elements == null) return 0;
        if (hint == null) { // the hint can sit above the model that has the elements
            current = ref;
            for (int i = 0; i < 32 && current != null && hint == null; i++) {
                JsonObject m = model(current);
                if (m == null) break;
                if (m.has("render_type")) hint = m.get("render_type").getAsString();
                current = m.has("parent") ? m.get("parent").getAsString() : null;
            }
        }
        if (hint != null && hint.endsWith("translucent") && !CONVERTED.contains(ref)) return 0;
        int added = 0;
        for (JsonElement el : elements) {
            JsonObject element = el.getAsJsonObject();
            if (element.has("rotation")) {
                JsonObject rot = element.get("rotation").isJsonObject() ? element.getAsJsonObject("rotation") : null;
                if (rot == null || !rot.has("angle") || rot.get("angle").getAsFloat() != 0.0f) continue;
                boolean vanillaKeys = true;
                for (String key : rot.keySet()) vanillaKeys &= key.equals("angle") || key.equals("axis") || key.equals("origin") || key.equals("rescale");
                if (!vanillaKeys) continue; // another mod's own rotation format
            }
            float[] from = vec(element.getAsJsonArray("from")), to = vec(element.getAsJsonArray("to"));
            if (from == null || to == null) continue;
            if (!element.has("faces")) continue;
            for (Map.Entry<String, JsonElement> face : element.getAsJsonObject("faces").entrySet()) {
                if (!CORNERS.containsKey(face.getKey()) || !face.getValue().isJsonObject()) continue;
                JsonObject f = face.getValue().getAsJsonObject();
                if (f.has("cullface") && java.util.Arrays.asList(NAMES).contains(f.get("cullface").getAsString().toLowerCase())) continue;
                if (from[0] > to[0] || from[1] > to[1] || from[2] > to[2]) continue; // inverted: the report keeps these
                float[] x = new float[4], y = new float[4], z = new float[4];
                int[][] corners = CORNERS.get(face.getKey());
                for (int i = 0; i < 4; i++) {
                    x[i] = (corners[i][0] == 0 ? from[0] : to[0]) / 16.0f;
                    y[i] = (corners[i][1] == 0 ? from[1] : to[1]) / 16.0f;
                    z[i] = (corners[i][2] == 0 ? from[2] : to[2]) / 16.0f;
                }
                if (RenderFixRules.classify(x, y, z, facing(x, y, z)) >= 0) added++;
            }
        }
        return added;
    }

    static float[] vec(JsonArray a) {
        if (a == null || a.size() != 3) return null;
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    /** FaceBakery.calculateFacing: Direction.getNearest of the winding normal (first direction on a tie, NORTH for none) */
    static int facing(float[] x, float[] y, float[] z) {
        float ux = x[1] - x[0], uy = y[1] - y[0], uz = z[1] - z[0];
        float vx = x[2] - x[1], vy = y[2] - y[1], vz = z[2] - z[1];
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        int best = 2;
        float bestDot = Float.MIN_VALUE;
        for (int d = 0; d < 6; d++) {
            float dot = nx * NORMALS[d][0] + ny * NORMALS[d][1] + nz * NORMALS[d][2];
            if (dot > bestDot) {
                bestDot = dot;
                best = d;
            }
        }
        return best;
    }
}
