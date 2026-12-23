import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Offline HPROF 1.0.2 owner analysis: exact dominator tree, retained sizes, owner tables.
 *
 * Usage: java -Xmx9g tools/HprofOwners.java &lt;heap.hprof&gt; &lt;out.md&gt;
 *
 * Method (all primitive arrays, no per-object Java objects):
 *  pass 0  parse STRING/LOAD_CLASS/CLASS_DUMP, count objects and reference slots
 *  pass 1  index every object (open-addressing id -> index map), class key and shallow size
 *  pass 2  resolve references into a forward CSR graph, collect GC roots (+ every class mirror)
 *  then    reverse CSR, iterative DFS post-order from a virtual root, Cooper-Harvey-Kennedy
 *          iterative dominators (exact), retained size / dominated count accumulation,
 *          dominator-tree traversal for owner tables, BFS shortest paths from roots,
 *          pass 4 resolves field names on the few path edges that are printed.
 * Edges: instance ref fields, object array elements, class statics, class->class loader.
 * Not edges: Reference.referent (weak/soft/phantom), instance->class. Objects only reachable
 * through referents are reported as "unreachable" (a limitation).
 * Shallow size = HotSpot instance size from CLASS_DUMP, arrays 16 + n*elem (refs 4 or 8
 * auto-detected from java.lang.String), aligned to 8.
 */
public class HprofOwners {
    // ------------------------------------------------------------------ state
    static Path file;
    static long fileSize;
    static int idSize;
    static int refSize = 4;
    static int nodeCtr;
    static int N;
    static int classObjs;
    static long eUpper;
    static long t0 = System.nanoTime();

    static final class LMap {
        long[] k;
        int[] v;
        int n;
        int cap;

        LMap(int cap) {
            this.cap = cap;
            k = new long[cap];
            v = new int[cap];
        }

        static int slot(long id, int cap) {
            long h = id * 0x9E3779B97F4A7C15L;
            return (int) (((h >>> 32) * cap) >>> 32);
        }

        void put(long id, int val) {
            if (n + 1 > cap * 0.85) grow();
            int i = slot(id, cap);
            while (k[i] != 0 && k[i] != id) if (++i == cap) i = 0;
            if (k[i] == 0) {
                k[i] = id;
                n++;
            }
            v[i] = val;
        }

        int get(long id) {
            int i = slot(id, cap);
            while (true) {
                long x = k[i];
                if (x == id) return v[i];
                if (x == 0) return -1;
                if (++i == cap) i = 0;
            }
        }

        void grow() {
            long[] ok = k;
            int[] ov = v;
            cap = cap * 2 + 1;
            k = new long[cap];
            v = new int[cap];
            n = 0;
            for (int i = 0; i < ok.length; i++) if (ok[i] != 0) put(ok[i], ov[i]);
        }
    }

    // strings pool (names only)
    static LMap strIdx = new LMap(1 << 20);
    static byte[] pool = new byte[1 << 22];
    static int poolLen;

    static String str(long id) {
        int o = strIdx.get(id);
        if (o < 0) return "?" + Long.toHexString(id);
        int len = ((pool[o] & 255) << 24) | ((pool[o + 1] & 255) << 16) | ((pool[o + 2] & 255) << 8) | (pool[o + 3] & 255);
        return new String(pool, o + 4, len, StandardCharsets.UTF_8);
    }

    static final class Cls {
        long id, superId, loaderId, nameId;
        String name;
        int instSize;
        byte[] ft = new byte[0];
        long[] fn = new long[0];
        int superIdx = -1;
        int[] refOffs;
        String[] refNames;
        int dataLen;
        boolean refKind;
        boolean laid;
        long staticPrim;
        int staticRefs;
        int mirrorSize;
        int end = -1;
        int real;
    }

    static ArrayList<Cls> classes = new ArrayList<>();
    static LMap classIdx = new LMap(1 << 16);
    static int C; // class count after pass 0 (incl. pseudo prim array classes)
    static int[] primCls = new int[12];
    static int classClass = -1;
    static long minId = Long.MAX_VALUE, maxId;

    static Cls getCls(long id) {
        int i = classIdx.get(id);
        if (i >= 0) return classes.get(i);
        Cls c = new Cls();
        c.id = id;
        classIdx.put(id, classes.size());
        classes.add(c);
        return c;
    }

    // per node
    static LMap map;
    static int[] cls; // key: <C instance class, >=C mirror of key-C
    static int[] size;
    static int[] fwdStart;
    static int[] fwd;
    static int ep;
    static int[] rootNode = new int[1 << 16];
    static byte[] rootType = new byte[1 << 16];
    static int rootCount;

    static void addRoot(int node, int type) {
        if (rootCount == rootNode.length) {
            rootNode = Arrays.copyOf(rootNode, rootCount * 2);
            rootType = Arrays.copyOf(rootType, rootCount * 2);
        }
        rootNode[rootCount] = node;
        rootType[rootCount++] = (byte) type;
    }

    // pass 4 state
    static long[] wantedParent;
    static HashMap<Integer, int[]> wantChildren = new HashMap<>();
    static HashMap<Long, String> edgeLabel = new HashMap<>();

    // ------------------------------------------------------------------ reader
    static final class Rd {
        final FileChannel ch;
        final byte[] buf;
        final ByteBuffer bb;
        int pos, lim;
        long base;

        Rd(Path p, int n) throws IOException {
            ch = FileChannel.open(p, StandardOpenOption.READ);
            buf = new byte[n];
            bb = ByteBuffer.wrap(buf);
        }

        long filePos() {
            return base + pos;
        }

        boolean eof() throws IOException {
            if (pos < lim) return false;
            refill(1);
            return lim == pos;
        }

        void refill(int need) throws IOException {
            int rem = lim - pos;
            System.arraycopy(buf, pos, buf, 0, rem);
            base += pos;
            pos = 0;
            lim = rem;
            while (lim < need) {
                bb.limit(buf.length);
                bb.position(lim);
                int n = ch.read(bb);
                if (n < 0) break;
                lim += n;
            }
            // opportunistic fill of the rest
            if (lim < buf.length) {
                bb.limit(buf.length);
                bb.position(lim);
                int n = ch.read(bb);
                if (n > 0) lim += n;
            }
        }

        void ensure(int n) throws IOException {
            if (lim - pos < n) {
                refill(n);
                if (lim - pos < n) throw new IOException("unexpected EOF at " + filePos());
            }
        }

        void skip(long n) throws IOException {
            if (n <= lim - pos) {
                pos += (int) n;
            } else {
                long target = filePos() + n;
                ch.position(target);
                base = target;
                pos = 0;
                lim = 0;
            }
        }

        int u1() throws IOException {
            ensure(1);
            return buf[pos++] & 255;
        }

        int u2() throws IOException {
            ensure(2);
            int v = ((buf[pos] & 255) << 8) | (buf[pos + 1] & 255);
            pos += 2;
            return v;
        }

        int u4() throws IOException {
            ensure(4);
            int v = bb.getInt(pos);
            pos += 4;
            return v;
        }

        long id() throws IOException {
            ensure(8);
            long v = idSize == 8 ? bb.getLong(pos) : (bb.getInt(pos) & 0xFFFFFFFFL);
            pos += idSize;
            return v;
        }

        long idAt(int i) {
            return idSize == 8 ? bb.getLong(i) : (bb.getInt(i) & 0xFFFFFFFFL);
        }
    }

    static int tsz(int t) {
        switch (t) {
            case 2: return idSize;
            case 4: case 8: return 1;
            case 5: case 9: return 2;
            case 6: case 10: return 4;
            case 7: case 11: return 8;
            default: throw new IllegalStateException("bad type " + t);
        }
    }

    static int esz(int t) {
        return t == 2 ? refSize : tsz(t);
    }

    static final String[] PRIM = {null, null, "Object", null, "boolean", "char", "float", "double", "byte", "short", "int", "long"};

    static int align8(long v) {
        return (int) ((v + 7) & ~7L);
    }

    // ------------------------------------------------------------------ parsing
    static void progress(Rd r, String what) {
        long pct = r.filePos() * 100 / Math.max(1, fileSize);
        if (pct != lastPct && pct % 10 == 0) {
            lastPct = pct;
            log(what + " " + pct + "%");
        }
    }

    static long lastPct = -1;

    static void log(String s) {
        System.err.printf(Locale.ROOT, "[%6.1fs] %s%n", (System.nanoTime() - t0) / 1e9, s);
    }

    static void run(int pass) throws IOException {
        Rd r = new Rd(file, 32 << 20);
        while (r.u1() != 0) {
        }
        idSize = r.u4();
        r.skip(8);
        nodeCtr = 0;
        ep = 0;
        lastPct = -1;
        while (!r.eof()) {
            int tag = r.u1();
            r.skip(4);
            long len = r.u4() & 0xFFFFFFFFL;
            switch (tag) {
                case 0x01:
                    if (pass == 0) readString(r, len);
                    else r.skip(len);
                    break;
                case 0x02:
                    if (pass == 0) {
                        r.skip(4);
                        long cid = r.id();
                        r.skip(4);
                        getCls(cid).nameId = r.id();
                    } else r.skip(len);
                    break;
                case 0x0C:
                case 0x1C:
                    heap(r, len, pass);
                    break;
                default:
                    r.skip(len);
            }
            progress(r, "pass " + pass);
        }
        r.ch.close();
    }

    static void readString(Rd r, long len) throws IOException {
        long id = r.id();
        int n = (int) (len - idSize);
        if (n > r.buf.length) {
            r.skip(n);
            return;
        }
        r.ensure(n);
        if (poolLen + n + 4 > pool.length) pool = Arrays.copyOf(pool, Math.max(pool.length * 2, poolLen + n + 4));
        strIdx.put(id, poolLen);
        pool[poolLen] = (byte) (n >>> 24);
        pool[poolLen + 1] = (byte) (n >>> 16);
        pool[poolLen + 2] = (byte) (n >>> 8);
        pool[poolLen + 3] = (byte) n;
        System.arraycopy(r.buf, r.pos, pool, poolLen + 4, n);
        poolLen += n + 4;
        r.pos += n;
    }

    static void heap(Rd r, long len, int pass) throws IOException {
        long end = r.filePos() + len;
        while (r.filePos() < end) {
            int t = r.u1();
            switch (t) {
                case 0xFF: root(r, pass, t, 0); break;
                case 0x01: root(r, pass, t, idSize); break;
                case 0x02: case 0x03: root(r, pass, t, 8); break;
                case 0x04: case 0x06: root(r, pass, t, 4); break;
                case 0x05: case 0x07: root(r, pass, t, 0); break;
                case 0x08: root(r, pass, t, 8); break;
                case 0x20: classDump(r, pass); break;
                case 0x21: instance(r, pass); break;
                case 0x22: objArray(r, pass); break;
                case 0x23: primArray(r, pass); break;
                default: throw new IOException("unsupported heap sub-record 0x" + Integer.toHexString(t) + " at " + r.filePos());
            }
        }
    }

    static void root(Rd r, int pass, int t, int extra) throws IOException {
        long id = r.id();
        r.skip(extra);
        if (pass == 2) {
            int n = map.get(id);
            if (n >= 0) addRoot(n, t);
        }
    }

    static void classDump(Rd r, int pass) throws IOException {
        long id = r.id();
        r.skip(4);
        long sup = r.id();
        long loader = r.id();
        r.skip(idSize * 4L);
        int isz = r.u4();
        int cp = r.u2();
        for (int i = 0; i < cp; i++) {
            r.skip(2);
            int ty = r.u1();
            r.skip(tsz(ty));
        }
        int node = -1;
        Cls c = null;
        int cidx = -1;
        if (pass == 0) {
            c = getCls(id);
            N++;
            classObjs++;
            c.superId = sup;
            c.loaderId = loader;
            c.instSize = isz;
            if (loader != 0) eUpper++;
        } else {
            cidx = classIdx.get(id);
            node = nodeCtr++;
            if (pass == 1) {
                map.put(id, node);
                cls[node] = C + cidx;
                size[node] = classes.get(cidx).mirrorSize;
            } else if (pass == 2) {
                fwdStart[node] = ep;
                addRoot(node, 100);
                if (loader != 0) {
                    int t = map.get(loader);
                    if (t >= 0) fwd[ep++] = t;
                }
            }
        }
        boolean want = pass == 4 && isWanted(node);
        int ns = r.u2();
        long prim = 0;
        int refs = 0;
        for (int i = 0; i < ns; i++) {
            long nm = r.id();
            int ty = r.u1();
            if (ty == 2) {
                long v = r.id();
                refs++;
                if (v != 0) {
                    if (pass == 0) eUpper++;
                    else if (pass == 2) {
                        int t = map.get(v);
                        if (t >= 0) fwd[ep++] = t;
                    } else if (want) {
                        int t = map.get(v);
                        if (t >= 0) checkWanted(node, t, "static " + classes.get(cidx).name + "." + str(nm));
                    }
                }
            } else {
                prim += tsz(ty);
                r.skip(tsz(ty));
            }
        }
        if (pass == 4 && want && loader != 0) {
            int t = map.get(loader);
            if (t >= 0) checkWanted(node, t, "<classloader of " + classes.get(cidx).name + ">");
        }
        int nf = r.u2();
        if (pass == 0) {
            c.staticPrim = prim;
            c.staticRefs = refs;
            c.ft = new byte[nf];
            c.fn = new long[nf];
        }
        for (int i = 0; i < nf; i++) {
            long nm = r.id();
            int ty = r.u1();
            if (pass == 0) {
                c.fn[i] = nm;
                c.ft[i] = (byte) ty;
            }
        }
    }

    static boolean isWanted(int node) {
        return (wantedParent[node >>> 6] & (1L << node)) != 0;
    }

    static void checkWanted(int parent, int child, String label) {
        int[] ch = wantChildren.get(parent);
        if (ch == null) return;
        for (int c : ch) if (c == child) {
            edgeLabel.putIfAbsent(((long) parent << 32) | child, label);
            return;
        }
    }

    static void instance(Rd r, int pass) throws IOException {
        long id = r.id();
        r.skip(4);
        long cid = r.id();
        int len = r.u4();
        int ci = classIdx.get(cid);
        if (ci < 0) throw new IOException("instance of unknown class " + cid);
        Cls c = classes.get(ci);
        if (pass == 0) {
            span(id);
            if (!layoutsReady) prepareLayouts();
            r.ensure(len);
            int n = 0;
            for (int off : c.refOffs) if (r.idAt(r.pos + off) != 0) n++;
            eUpper += n;
            N++;
            r.pos += len;
            return;
        }
        int node = nodeCtr++;
        if (pass == 1) {
            map.put(id, node);
            cls[node] = ci;
            size[node] = c.real;
            r.skip(len);
        } else if (pass == 2) {
            fwdStart[node] = ep;
            if (c.refOffs.length > 0) {
                r.ensure(len);
                int b = r.pos;
                for (int off : c.refOffs) {
                    long v = r.idAt(b + off);
                    if (v != 0) {
                        int t = map.get(v);
                        if (t >= 0) fwd[ep++] = t;
                    }
                }
            }
            r.skip(len);
        } else {
            if (c.refOffs.length > 0 && isWanted(node)) {
                r.ensure(len);
                int b = r.pos;
                for (int k = 0; k < c.refOffs.length; k++) {
                    long v = r.idAt(b + c.refOffs[k]);
                    if (v != 0) {
                        int t = map.get(v);
                        if (t >= 0) checkWanted(node, t, c.refNames[k]);
                    }
                }
            }
            r.skip(len);
        }
    }

    static void objArray(Rd r, int pass) throws IOException {
        long id = r.id();
        r.skip(4);
        int n = r.u4();
        long cid = r.id();
        int ci = classIdx.get(cid);
        if (ci < 0 && pass > 0) throw new IOException("array of unknown class " + cid);
        int node = pass == 0 ? -1 : nodeCtr++;
        boolean want = pass == 4 && isWanted(node);
        if (pass == 0) {
            N++;
            span(id);
        } else if (pass == 1) {
            map.put(id, node);
            cls[node] = ci;
            size[node] = align8(16L + (long) n * refSize);
        } else if (pass == 2) fwdStart[node] = ep;
        int remaining = n;
        int idx = 0;
        if (pass == 1 || (pass == 4 && !want)) {
            r.skip((long) n * idSize);
            return;
        }
        int chunkMax = (r.buf.length / idSize) / 2;
        while (remaining > 0) {
            int chunk = Math.min(remaining, chunkMax);
            r.ensure(chunk * idSize);
            int b = r.pos;
            for (int j = 0; j < chunk; j++) {
                long v = r.idAt(b + j * idSize);
                if (v == 0) continue;
                if (pass == 0) eUpper++;
                else {
                    int t = map.get(v);
                    if (t < 0) continue;
                    if (pass == 2) fwd[ep++] = t;
                    else checkWanted(node, t, "[" + (idx + j) + "]");
                }
            }
            r.pos += chunk * idSize;
            idx += chunk;
            remaining -= chunk;
        }
    }

    static void primArray(Rd r, int pass) throws IOException {
        long id = r.id();
        r.skip(4);
        int n = r.u4();
        int ty = r.u1();
        int es = tsz(ty);
        if (pass == 0) {
            N++;
            span(id);
        } else {
            int node = nodeCtr++;
            if (pass == 1) {
                map.put(id, node);
                cls[node] = primCls[ty];
                size[node] = align8(16L + (long) n * es);
            } else if (pass == 2) fwdStart[node] = ep;
        }
        r.skip((long) n * es);
    }

    static void span(long id) {
        if (id < minId) minId = id;
        if (id > maxId) maxId = id;
    }

    /** HotSpot-like field layout size: header 12, superclass fields first, 8-byte fields aligned, align 8. */
    static void computeReal(Cls c) {
        if (c.end >= 0) return;
        Cls s = c.superIdx >= 0 ? classes.get(c.superIdx) : null;
        int end = 12;
        if (s != null) {
            computeReal(s);
            end = s.end;
        }
        int n8 = 0, small = 0, own = 0;
        for (int ty : c.ft) {
            int z = ty == 2 ? refSize : tsz(ty);
            own += z;
            if (z == 8) n8++;
            else small += z;
        }
        int extra = 0;
        if (n8 > 0 && end % 8 != 0 && small < 8 - end % 8) extra = 8 - end % 8 - small;
        c.end = end + own + extra;
        c.real = align8(c.end);
    }

    static boolean layoutsReady;

    static void prepareLayouts() {
        layoutsReady = true;
        for (Cls c : classes) {
            c.name = c.nameId == 0 ? "?" + Long.toHexString(c.id) : normName(str(c.nameId));
            c.superIdx = c.superId == 0 ? -1 : classIdx.get(c.superId);
        }
        for (Cls c : classes) layout(c);
    }

    static void layout(Cls c) {
        if (c.laid) return;
        c.laid = true;
        Cls s = c.superIdx >= 0 ? classes.get(c.superIdx) : null;
        if (s != null) layout(s);
        ArrayList<Integer> offs = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();
        int off = 0;
        for (int i = 0; i < c.ft.length; i++) {
            int ty = c.ft[i];
            if (ty == 2) {
                String fname = str(c.fn[i]);
                boolean referent = c.name.equals("java.lang.ref.Reference") && fname.equals("referent");
                if (!referent) {
                    offs.add(off);
                    names.add(c.name + "." + fname);
                }
            }
            off += tsz(ty);
        }
        c.dataLen = off;
        c.refKind = c.name.equals("java.lang.ref.Reference");
        if (s != null) {
            for (int i = 0; i < s.refOffs.length; i++) {
                offs.add(off + s.refOffs[i]);
                names.add(s.refNames[i]);
            }
            c.dataLen += s.dataLen;
            c.refKind |= s.refKind;
        }
        c.refOffs = new int[offs.size()];
        for (int i = 0; i < c.refOffs.length; i++) c.refOffs[i] = offs.get(i);
        c.refNames = names.toArray(new String[0]);
    }

    static String normName(String n) {
        if (n.startsWith("[")) {
            int dims = 0;
            while (n.charAt(dims) == '[') dims++;
            String e;
            char t = n.charAt(dims);
            switch (t) {
                case 'L': e = n.substring(dims + 1, n.length() - 1).replace('/', '.'); break;
                case 'B': e = "byte"; break;
                case 'C': e = "char"; break;
                case 'D': e = "double"; break;
                case 'F': e = "float"; break;
                case 'I': e = "int"; break;
                case 'J': e = "long"; break;
                case 'S': e = "short"; break;
                case 'Z': e = "boolean"; break;
                default: e = n;
            }
            StringBuilder sb = new StringBuilder(e);
            for (int i = 0; i < dims; i++) sb.append("[]");
            return sb.toString();
        }
        return n.replace('/', '.');
    }

    // ------------------------------------------------------------------ grouping
    static String pkgGroup(String cn) {
        while (cn.endsWith("[]")) cn = cn.substring(0, cn.length() - 2);
        switch (cn) {
            case "byte": case "char": case "int": case "long": case "short": case "float": case "double": case "boolean":
                return "(primitive arrays)";
            default:
        }
        if (cn.startsWith("java.") || cn.startsWith("javax.") || cn.startsWith("jdk.") || cn.startsWith("sun.") || cn.startsWith("com.sun."))
            return "JDK (java/javax/jdk/sun)";
        if (cn.startsWith("net.minecraftforge.")) return "net.minecraftforge.*";
        if (cn.startsWith("net.minecraft.")) return "net.minecraft.*";
        if (cn.startsWith("com.mojang.")) return "com.mojang.*";
        if (cn.startsWith("dev.lull.")) return "dev.lull.* (Sleepium)";
        if (cn.startsWith("me.jellysquid.")) return "me.jellysquid.*";
        if (cn.startsWith("com.seibel.")) return "com.seibel.* (Distant Horizons)";
        if (cn.startsWith("xaero.")) return "xaero.*";
        if (cn.startsWith("it.unimi.")) return "it.unimi.* (fastutil)";
        if (cn.startsWith("com.google.common.")) return "com.google.common (Guava)";
        if (cn.startsWith("org.lwjgl.")) return "org.lwjgl.*";
        if (cn.startsWith("org.spongepowered.")) return "org.spongepowered.*";
        String[] p = cn.split("\\.");
        if (p.length <= 1) return "(default package) " + cn;
        boolean tld = p[0].equals("com") || p[0].equals("org") || p[0].equals("net") || p[0].equals("io") || p[0].equals("me") || p[0].equals("dev");
        int n = Math.min(p.length - 1, tld ? 3 : 2);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(i > 0 ? "." : "").append(p[i]);
        return sb.append(".*").toString();
    }

    static boolean libGroup(String g) {
        return g.startsWith("JDK") || g.startsWith("(primitive") || g.startsWith("it.unimi") || g.startsWith("com.google.common");
    }

    static String keyName(int key) {
        return key < C ? classes.get(key).name : "class " + classes.get(key - C).name;
    }

    static String mib(long b) {
        return String.format(Locale.ROOT, "%.1f MiB", b / 1048576.0);
    }

    static String pct(long b, long tot) {
        return String.format(Locale.ROOT, "%.2f%%", 100.0 * b / Math.max(1, tot));
    }

    // ------------------------------------------------------------------ main
    public static void main(String[] a) throws Exception {
        if (a.length < 2) {
            System.err.println("usage: java -Xmx9g tools/HprofOwners.java <heap.hprof> <out.md>");
            return;
        }
        file = Paths.get(a[0]);
        Path out = Paths.get(a[1]);
        fileSize = Files.size(file);
        String cmd = "java -Xmx9g tools/HprofOwners.java " + a[0] + " " + a[1];
        log("pass 0: classes, counts");
        run(0);
        if (!layoutsReady) prepareLayouts();
        // pseudo prim array classes
        for (int t = 4; t <= 11; t++) {
            Cls c = new Cls();
            c.name = PRIM[t] + "[]";
            c.refOffs = new int[0];
            c.refNames = new String[0];
            c.laid = true;
            primCls[t] = classes.size();
            classes.add(c);
        }
        C = classes.size();
        for (int i = 0; i < C; i++) if (classes.get(i).name.equals("java.lang.Class")) classClass = i;
        refSize = (maxId - minId) < (32L << 30) ? 4 : 8;
        String ov = System.getProperty("hprof.refSize");
        if (ov != null) refSize = Integer.parseInt(ov);
        log("object id span " + (maxId - minId) / 1048576 + " MiB -> reference size " + refSize);
        for (Cls c : classes) computeReal(c);
        for (Cls c : classes) {
            int base = classClass >= 0 ? classes.get(classClass).real : 0;
            c.mirrorSize = align8(base + c.staticPrim + (long) c.staticRefs * refSize);
        }
        log("objects N=" + N + " (classes " + classObjs + ") refs<=" + eUpper + " refSize=" + refSize + " idSize=" + idSize);
        if (eUpper > Integer.MAX_VALUE - 16) throw new IllegalStateException("too many references for int CSR: " + eUpper);
        map = new LMap((int) Math.min(Integer.MAX_VALUE - 8, (long) (N * 1.3) + 1024));
        cls = new int[N];
        size = new int[N];
        fwdStart = new int[N + 1];
        fwd = new int[(int) eUpper];
        log("pass 1: index objects");
        run(1);
        if (nodeCtr != N) throw new IllegalStateException("node count mismatch " + nodeCtr + " vs " + N);
        log("pass 2: edges and roots");
        run(2);
        fwdStart[N] = ep;
        final int E = ep;
        log("edges=" + E + " roots=" + rootCount);

        long totalShallow = 0;
        for (int i = 0; i < N; i++) totalShallow += size[i];

        // ---- reverse CSR
        log("reverse graph");
        int[] rs = new int[N + 2];
        for (int e = 0; e < E; e++) rs[fwd[e]]++;
        for (int i = 0; i < rootCount; i++) rs[rootNode[i]]++;
        int acc = 0;
        for (int v = 0; v < N; v++) {
            acc += rs[v];
            rs[v] = acc;
        }
        rs[N] = acc;
        rs[N + 1] = acc;
        int[] rev = new int[acc];
        for (int u = 0; u < N; u++) {
            for (int e = fwdStart[u], ee = fwdStart[u + 1]; e < ee; e++) rev[--rs[fwd[e]]] = u;
        }
        for (int i = 0; i < rootCount; i++) rev[--rs[rootNode[i]]] = N;

        // ---- DFS postorder from virtual root N
        log("DFS postorder");
        int[] po = new int[N + 1];
        Arrays.fill(po, -1);
        int[] order = new int[N + 1];
        int M;
        {
            int[] stN = new int[N + 1];
            int[] stP = new int[N + 1];
            int sp = 0;
            stN[0] = N;
            stP[0] = 0;
            po[N] = -2;
            int counter = 0;
            while (sp >= 0) {
                int u = stN[sp];
                int p = stP[sp];
                int v = -1;
                if (u == N) {
                    if (p < rootCount) {
                        stP[sp] = p + 1;
                        v = rootNode[p];
                    }
                } else {
                    int e = fwdStart[u] + p;
                    if (e < fwdStart[u + 1]) {
                        stP[sp] = p + 1;
                        v = fwd[e];
                    }
                }
                if (v >= 0) {
                    if (po[v] == -1) {
                        po[v] = -2;
                        sp++;
                        stN[sp] = v;
                        stP[sp] = 0;
                    }
                } else {
                    po[u] = counter;
                    order[counter++] = u;
                    sp--;
                }
            }
            M = counter;
        }
        log("reachable nodes (incl. virtual root) M=" + M + " of " + (N + 1));
        long unreachBytes = 0;
        long unreachCount = 0;
        for (int i = 0; i < N; i++) if (po[i] < 0) {
            unreachBytes += size[i];
            unreachCount++;
        }

        // ---- dominators (Cooper-Harvey-Kennedy), po space
        int[] idom = new int[M];
        Arrays.fill(idom, -1);
        idom[M - 1] = M - 1;
        boolean changed = true;
        int iter = 0;
        while (changed) {
            changed = false;
            iter++;
            for (int p = M - 2; p >= 0; p--) {
                int b = order[p];
                int ni = -1;
                for (int e = rs[b], ee = rs[b + 1]; e < ee; e++) {
                    int q = po[rev[e]];
                    if (q < 0 || idom[q] < 0) continue;
                    if (ni < 0) ni = q;
                    else {
                        int f1 = q, f2 = ni;
                        while (f1 != f2) {
                            while (f1 < f2) f1 = idom[f1];
                            while (f2 < f1) f2 = idom[f2];
                        }
                        ni = f1;
                    }
                }
                if (idom[p] != ni) {
                    idom[p] = ni;
                    changed = true;
                }
            }
            log("dominator iteration " + iter + (changed ? " (changed)" : " (stable)"));
        }
        rev = null;
        rs = null;

        // ---- retained size and dominated counts
        long[] ret = new long[M];
        int[] cnt = new int[M];
        for (int p = 0; p < M - 1; p++) {
            ret[p] = size[order[p]];
            cnt[p] = 1;
        }
        for (int p = 0; p < M - 1; p++) {
            ret[idom[p]] += ret[p];
            cnt[idom[p]] += cnt[p];
        }
        final long total = ret[M - 1];
        log("retained total " + mib(total) + ", shallow total (all nodes) " + mib(totalShallow) + ", unreachable " + mib(unreachBytes));

        // ---- candidate owners
        double thrD = total / 10.0;
        long thr = (long) thrD;
        int candN = 0;
        long prevThr = thr;
        while (true) {
            candN = 0;
            for (int p = 0; p < M - 1; p++) if (ret[p] >= thr) candN++;
            if (candN > 5000 && prevThr > thr) {
                thr = prevThr;
                candN = 0;
                for (int p = 0; p < M - 1; p++) if (ret[p] >= thr) candN++;
                break;
            }
            if (candN >= 1500 || thr < total / 2500) break;
            prevThr = thr;
            thr = (long) (thr / 1.15);
        }
        while (candN > 5000) {
            thr = (long) (thr * 1.1) + 1;
            candN = 0;
            for (int p = 0; p < M - 1; p++) if (ret[p] >= thr) candN++;
        }
        Integer[] cand = new Integer[candN];
        {
            int k = 0;
            for (int p = 0; p < M - 1; p++) if (ret[p] >= thr) cand[k++] = p;
        }
        final long[] retF = ret;
        Arrays.sort(cand, (x, y) -> Long.compare(retF[y], retF[x]));
        int K = candN;
        int[] candIdx = new int[M];
        Arrays.fill(candIdx, -1);
        for (int k = 0; k < K; k++) candIdx[cand[k]] = k;
        log("candidate owners K=" + K + " threshold " + mib(thr));

        // ---- groups
        int nKeys = 2 * C;
        int[] grpOfKey = new int[nKeys];
        HashMap<String, Integer> grpIds = new HashMap<>();
        ArrayList<String> grpNames = new ArrayList<>();
        for (int k = 0; k < nKeys; k++) {
            String g = pkgGroup(classes.get(k < C ? k : k - C).name);
            Integer id = grpIds.get(g);
            if (id == null) {
                id = grpNames.size();
                grpIds.put(g, id);
                grpNames.add(g);
            }
            grpOfKey[k] = id;
        }
        int G = grpNames.size();
        boolean[] libKey = new boolean[nKeys];
        for (int k = 0; k < nKeys; k++) libKey[k] = libGroup(grpNames.get(grpOfKey[k]));

        String[] interestNames = {
            "net.minecraft.client.resources.model.ModelResourceLocation",
            "net.minecraft.client.renderer.block.model.BakedQuad",
            "net.minecraft.world.level.block.state.BlockState",
            "java.lang.String", "byte[]", "int[]", "java.util.HashMap$Node", "net.minecraft.resources.ResourceLocation",
            "java.lang.Object[]", "float[]", "long[]", "char[]"};
        int nI = interestNames.length;
        int[] interestOf = new int[nKeys];
        Arrays.fill(interestOf, -1);
        for (int i = 0; i < nI; i++) for (int k = 0; k < C; k++) if (classes.get(k).name.equals(interestNames[i])) interestOf[k] = i;

        long[] outC = new long[nKeys];
        int[] cntC = new int[nKeys];
        long[] outG = new long[G];
        int[] cntG = new int[G];
        long[] shC = new long[nKeys];
        long[] numC = new long[nKeys];
        long[] ownApp = new long[nKeys + 1];
        long[] ownAppN = new long[nKeys + 1];
        long[][] mSh = new long[nI][K + 1];
        long[][] mRet = new long[nI][K + 1];
        long[][] mCnt = new long[nI][K + 1];
        long[] iRet = new long[nI];
        long[] iSh = new long[nI];
        long[] iCnt = new long[nI];

        // ---- dominator tree traversal
        log("dominator tree traversal");
        int[] cs = new int[M + 1];
        for (int p = 0; p < M - 1; p++) cs[idom[p]]++;
        int cacc = 0;
        for (int v = 0; v < M; v++) {
            cacc += cs[v];
            cs[v] = cacc;
        }
        cs[M] = cacc;
        int[] kids = new int[Math.max(1, cacc)];
        for (int p = M - 2; p >= 0; p--) kids[--cs[idom[p]]] = p;
        {
            int cap = 1 << 20;
            int[] stN = new int[cap], stP = new int[cap], stOw = new int[cap], stAp = new int[cap];
            int sp = 0;
            stN[0] = M - 1;
            stP[0] = cs[M - 1];
            stOw[0] = K;
            stAp[0] = nKeys;
            while (sp >= 0) {
                int x = stN[sp];
                int e = stP[sp];
                if (e < cs[x + 1]) {
                    stP[sp] = e + 1;
                    int y = kids[e];
                    int node = order[y];
                    int key = cls[node];
                    long sz = size[node];
                    long ry = ret[y];
                    boolean outerC = cntC[key]++ == 0;
                    if (outerC) outC[key] += ry;
                    int g = grpOfKey[key];
                    if (cntG[g]++ == 0) outG[g] += ry;
                    shC[key] += sz;
                    numC[key]++;
                    int ap = libKey[key] ? stAp[sp] : key;
                    ownApp[ap] += sz;
                    ownAppN[ap]++;
                    int ow = candIdx[y] >= 0 ? candIdx[y] : stOw[sp];
                    int ii = interestOf[key];
                    if (ii >= 0) {
                        mSh[ii][ow] += sz;
                        mCnt[ii][ow]++;
                        iSh[ii] += sz;
                        iCnt[ii]++;
                        if (outerC) {
                            mRet[ii][ow] += ry;
                            iRet[ii] += ry;
                        }
                    }
                    sp++;
                    if (sp == stN.length) {
                        int nc = stN.length * 2;
                        stN = Arrays.copyOf(stN, nc);
                        stP = Arrays.copyOf(stP, nc);
                        stOw = Arrays.copyOf(stOw, nc);
                        stAp = Arrays.copyOf(stAp, nc);
                    }
                    stN[sp] = y;
                    stP[sp] = cs[y];
                    stOw[sp] = ow;
                    stAp[sp] = ap;
                } else {
                    if (sp > 0) {
                        int key = cls[order[x]];
                        cntC[key]--;
                        cntG[grpOfKey[key]]--;
                    }
                    sp--;
                }
            }
        }
        cs = null;
        kids = null;

        // ---- exclusive (within candidate tree) sizes
        long[] excl = new long[K];
        for (int k = 0; k < K; k++) excl[k] = ret[cand[k]];
        int[] candParent = new int[K];
        for (int k = 0; k < K; k++) {
            int ip = idom[cand[k]];
            candParent[k] = ip == M - 1 ? -1 : candIdx[ip];
            if (candParent[k] >= 0) excl[candParent[k]] -= ret[cand[k]];
        }
        Integer[] byExcl = new Integer[K];
        for (int k = 0; k < K; k++) byExcl[k] = k;
        final long[] exclF = excl;
        Arrays.sort(byExcl, (x, y) -> Long.compare(exclF[y], exclF[x]));

        // ---- BFS shortest paths from roots to wanted nodes
        int top = Math.min(40, K);
        ArrayList<Integer> targets = new ArrayList<>();
        for (int k = 0; k < top; k++) targets.add(k);
        for (int i = 0; i < top; i++) if (!targets.contains(byExcl[i])) targets.add(byExcl[i]);
        int[] targetNode = new int[targets.size()];
        for (int i = 0; i < targetNode.length; i++) targetNode[i] = order[cand[targets.get(i)]];
        log("BFS paths for " + targetNode.length + " holders");
        int[] parent = new int[N];
        Arrays.fill(parent, -1);
        {
            int[] queue = new int[N];
            int qh = 0, qt = 0;
            for (int i = 0; i < rootCount; i++) {
                int v = rootNode[i];
                if (parent[v] == -1) {
                    parent[v] = -2;
                    queue[qt++] = v;
                }
            }
            HashMap<Integer, Boolean> tset = new HashMap<>();
            for (int t : targetNode) tset.put(t, Boolean.TRUE);
            int remaining = 0;
            for (int t : tset.keySet()) if (parent[t] == -1) remaining++;
            while (qh < qt && remaining > 0) {
                int u = queue[qh++];
                for (int e = fwdStart[u], ee = fwdStart[u + 1]; e < ee; e++) {
                    int v = fwd[e];
                    if (parent[v] == -1) {
                        parent[v] = u;
                        queue[qt++] = v;
                        if (tset.containsKey(v)) remaining--;
                    }
                }
                if (tset.containsKey(u) && parent[u] == -2) { /* root target */ }
            }
        }
        fwd = null;

        // ---- wanted edges for field-name resolution
        ArrayList<int[]> pairs = new ArrayList<>();
        ArrayList<int[]> paths = new ArrayList<>();
        for (int t : targetNode) {
            ArrayList<Integer> chain = new ArrayList<>();
            int cur = t;
            int guard = 0;
            while (cur >= 0 && guard++ < 200000) {
                chain.add(cur);
                cur = parent[cur];
            }
            Collections.reverse(chain);
            int[] arr = new int[chain.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = chain.get(i);
            paths.add(arr);
            for (int i = 1; i < arr.length; i++) pairs.add(new int[]{arr[i - 1], arr[i]});
        }
        for (int k = 0; k < K; k++) {
            int ip = idom[cand[k]];
            if (ip != M - 1) pairs.add(new int[]{order[ip], order[cand[k]]});
        }
        wantedParent = new long[(N >>> 6) + 1];
        HashMap<Integer, ArrayList<Integer>> tmp = new HashMap<>();
        for (int[] pr : pairs) {
            wantedParent[pr[0] >>> 6] |= 1L << pr[0];
            tmp.computeIfAbsent(pr[0], z -> new ArrayList<>()).add(pr[1]);
        }
        for (Map.Entry<Integer, ArrayList<Integer>> en : tmp.entrySet()) {
            int[] arr = new int[en.getValue().size()];
            for (int i = 0; i < arr.length; i++) arr[i] = en.getValue().get(i);
            wantChildren.put(en.getKey(), arr);
        }
        log("pass 4: field names for " + pairs.size() + " edges");
        run(4);

        // root type lookup for candidate nodes
        HashMap<Integer, String> rootOf = new HashMap<>();
        HashMap<Integer, Boolean> need = new HashMap<>();
        for (int[] pa : paths) need.put(pa[0], Boolean.TRUE);
        for (int k = 0; k < K; k++) if (idom[cand[k]] == M - 1) need.put(order[cand[k]], Boolean.TRUE);
        for (int i = 0; i < rootCount; i++) {
            if (need.containsKey(rootNode[i]) && !rootOf.containsKey(rootNode[i])) rootOf.put(rootNode[i], rootName(rootType[i]));
        }

        // ---------------------------------------------------------------- report
        log("writing report");
        StringBuilder sb = new StringBuilder();
        sb.append("# Heap owners (retained size by dominator tree)\n\n");
        sb.append("- Heap dump: `").append(a[0]).append("` (").append(String.format(Locale.ROOT, "%.2f GiB", fileSize / 1073741824.0)).append(")\n");
        sb.append("- Command: `").append(cmd).append("`\n");
        sb.append("- Run time: ").append(String.format(Locale.ROOT, "%.0f s", (System.nanoTime() - t0) / 1e9)).append(", dominator iterations: ").append(iter).append("\n");
        sb.append("- Objects: ").append(N).append(" (incl. ").append(classObjs).append(" class mirrors), edges: ").append(E).append(", roots: ").append(rootCount).append(" (every class mirror is treated as a root)\n");
        sb.append("- Reachable retained total: **").append(mib(total)).append("**; all-object shallow sum: ").append(mib(totalShallow))
            .append("; unreachable (only via weak/soft referents or garbage): ").append(unreachCount).append(" objects / ").append(mib(unreachBytes)).append("\n");
        sb.append("- Method: exact dominator tree (iterative Cooper-Harvey-Kennedy, no approximation). Edges = instance refs, object-array elements, class statics, class to classloader. `Reference.referent` is NOT an edge (like MAT's default). Shallow size = HotSpot class-dump instance size, arrays 16 + n*elem, refs ")
            .append(refSize).append(" bytes.\n");
        sb.append("- Owner candidates: the ").append(K).append(" dominator-tree nodes with retained >= ").append(mib(thr)).append(" (closed under dominator parent). `Cn` = rank by retained.\n\n");

        sb.append("## 1. Dominator tree (candidates, retained >= max(0.5% total, threshold))\n\n```\n");
        long printThr = Math.max(thr, total / 200);
        ArrayList<ArrayList<Integer>> childC = new ArrayList<>();
        for (int k = 0; k < K; k++) childC.add(new ArrayList<>());
        ArrayList<Integer> tops = new ArrayList<>();
        for (int k = 0; k < K; k++) {
            if (candParent[k] < 0) tops.add(k);
            else childC.get(candParent[k]).add(k);
        }
        int[] lines = {0};
        for (int k : tops) printTree(sb, k, 0, childC, cand, order, parent, ret, cnt, excl, idom, M, total, printThr, rootOf, lines);
        sb.append("```\n\n");

        sb.append("## 2. Top 40 holders by retained size\n\n");
        sb.append("Nested holders overlap (a holder includes everything below it). Path = shortest route from a GC root (BFS), fields resolved from the dump.\n\n");
        sb.append("| # | retained | % | dominated objs | shallow | holder | dominator parent | path from root |\n|---|---|---|---|---|---|---|---|\n");
        for (int k = 0; k < top; k++) {
            sb.append(holderRow(k, k, cand, order, ret, cnt, idom, M, total, paths, targets, rootOf, candParent, k));
        }
        sb.append("\n### Top 40 holders by exclusive size (retained minus nested candidate holders)\n\n");
        sb.append("This is the list that answers who really owns the memory without double counting.\n\n");
        sb.append("| # | exclusive | % | retained | dominated objs | holder | dominator parent | path from root |\n|---|---|---|---|---|---|---|---|\n");
        for (int i = 0; i < top; i++) {
            int k = byExcl[i];
            sb.append(holderRowExcl(i, k, cand, order, ret, cnt, idom, M, total, paths, targets, rootOf, candParent, excl));
        }

        sb.append("\n## 3. Retained size grouped\n\n### 3a. By mod/package group (outermost objects only, no double counting inside a group)\n\n");
        sb.append("`outermost retained` sums retained size of objects of the group that have no dominator ancestor of the same group. `shallow` = own bytes of the group.\n\n");
        long[] shG = new long[G];
        long[] numG = new long[G];
        for (int k = 0; k < nKeys; k++) {
            shG[grpOfKey[k]] += shC[k];
            numG[grpOfKey[k]] += numC[k];
        }
        sb.append("| group | outermost retained | % | shallow | objects |\n|---|---|---|---|---|\n");
        Integer[] gOrd = new Integer[G];
        for (int g = 0; g < G; g++) gOrd[g] = g;
        final long[] outGF = outG;
        Arrays.sort(gOrd, (x, y) -> Long.compare(outGF[y], outGF[x]));
        for (int i = 0; i < Math.min(40, G); i++) {
            int g = gOrd[i];
            if (outG[g] == 0 && shG[g] == 0) break;
            sb.append("| ").append(grpNames.get(g)).append(" | ").append(mib(outG[g])).append(" | ").append(pct(outG[g], total)).append(" | ")
                .append(mib(shG[g])).append(" | ").append(numG[g]).append(" |\n");
        }

        sb.append("\n### 3b. By owning app class (library containers charged to their nearest non-library dominator)\n\n");
        sb.append("Each object's shallow bytes are charged to itself if its class is app/mod/Minecraft code, else to the nearest dominator ancestor that is. Library = JDK, primitive arrays, fastutil, Guava. This shows whose data structures hold the bytes.\n\n");
        sb.append("| owning class | charged bytes | % | objects charged | group |\n|---|---|---|---|---|\n");
        Integer[] aOrd = new Integer[nKeys + 1];
        for (int k = 0; k <= nKeys; k++) aOrd[k] = k;
        final long[] ownAppF = ownApp;
        Arrays.sort(aOrd, (x, y) -> Long.compare(ownAppF[y], ownAppF[x]));
        for (int i = 0; i < 60; i++) {
            int k = aOrd[i];
            if (ownApp[k] == 0) break;
            String nm = k == nKeys ? "(no app owner: JDK/primitive roots only)" : keyName(k);
            String gr = k == nKeys ? "" : grpNames.get(grpOfKey[k]);
            sb.append("| ").append(nm).append(" | ").append(mib(ownApp[k])).append(" | ").append(pct(ownApp[k], total)).append(" | ").append(ownAppN[k]).append(" | ").append(gr).append(" |\n");
        }
        long[] ownG = new long[G + 1];
        for (int k = 0; k < nKeys; k++) ownG[grpOfKey[k]] += ownApp[k];
        ownG[G] = ownApp[nKeys];
        sb.append("\n### 3c. By owning group (same charging as 3b)\n\n| group | charged bytes | % |\n|---|---|---|\n");
        Integer[] ogOrd = new Integer[G + 1];
        for (int g = 0; g <= G; g++) ogOrd[g] = g;
        final long[] ownGF = ownG;
        Arrays.sort(ogOrd, (x, y) -> Long.compare(ownGF[y], ownGF[x]));
        for (int i = 0; i < Math.min(30, G + 1); i++) {
            int g = ogOrd[i];
            if (ownG[g] == 0) break;
            sb.append("| ").append(g == G ? "(no app owner)" : grpNames.get(g)).append(" | ").append(mib(ownG[g])).append(" | ").append(pct(ownG[g], total)).append(" |\n");
        }

        sb.append("\n### 3d. By class: shallow histogram and outermost retained (top 60 by shallow)\n\n| class | objects | shallow | outermost retained |\n|---|---|---|---|\n");
        Integer[] cOrd = new Integer[nKeys];
        for (int k = 0; k < nKeys; k++) cOrd[k] = k;
        final long[] shCF = shC;
        Arrays.sort(cOrd, (x, y) -> Long.compare(shCF[y], shCF[x]));
        for (int i = 0; i < 60; i++) {
            int k = cOrd[i];
            if (shC[k] == 0) break;
            sb.append("| ").append(keyName(k)).append(" | ").append(numC[k]).append(" | ").append(mib(shC[k])).append(" | ").append(mib(outC[k])).append(" |\n");
        }
        sb.append("\n### 3e. By class: outermost retained (top 40)\n\n| class | outermost retained | % | objects |\n|---|---|---|---|\n");
        Arrays.sort(cOrd, (x, y) -> Long.compare(outC[y], outC[x]));
        for (int i = 0; i < 40; i++) {
            int k = cOrd[i];
            if (outC[k] == 0) break;
            sb.append("| ").append(keyName(k)).append(" | ").append(mib(outC[k])).append(" | ").append(pct(outC[k], total)).append(" | ").append(numC[k]).append(" |\n");
        }

        sb.append("\n## 4. Interest classes split by dominating holder\n\n");
        sb.append("Rows are the nearest candidate holder (`Cn`, see section 1) that dominates the objects. `shallow` columns add up to the class total; `retained` sums retained size of outermost objects of that class (a String includes its byte[] when it is the only owner, so rows overlap across classes).\n\n");
        sb.append("| class | objects | shallow | outermost retained |\n|---|---|---|---|\n");
        for (int i = 0; i < nI; i++) {
            sb.append("| ").append(interestNames[i]).append(" | ").append(iCnt[i]).append(" | ").append(mib(iSh[i])).append(" | ").append(mib(iRet[i])).append(" |\n");
        }
        for (int i = 0; i < nI; i++) {
            if (iCnt[i] == 0) continue;
            sb.append("\n### ").append(interestNames[i]).append(" by holder\n\n| holder | objects | shallow | outermost retained |\n|---|---|---|---|\n");
            Integer[] ordO = new Integer[K + 1];
            for (int k = 0; k <= K; k++) ordO[k] = k;
            final long[] mShF = mSh[i];
            Arrays.sort(ordO, (x, y) -> Long.compare(mShF[y], mShF[x]));
            for (int j = 0; j < 12; j++) {
                int k = ordO[j];
                if (mSh[i][k] == 0) break;
                String nm = k == K ? "(not under any candidate holder)" : "C" + k + " " + holderName(cand[k], order, idom, M);
                sb.append("| ").append(nm).append(" | ").append(mCnt[i][k]).append(" | ").append(mib(mSh[i][k])).append(" | ").append(mib(mRet[i][k])).append(" |\n");
            }
        }
        Files.createDirectories(out.toAbsolutePath().getParent());
        Files.writeString(out, sb.toString());
        log("done: " + out);
    }

    static String rootName(int t) {
        switch (t) {
            case 0xFF: return "ROOT_UNKNOWN";
            case 0x01: return "ROOT_JNI_GLOBAL";
            case 0x02: return "ROOT_JNI_LOCAL";
            case 0x03: return "ROOT_JAVA_FRAME";
            case 0x04: return "ROOT_NATIVE_STACK";
            case 0x05: return "ROOT_STICKY_CLASS";
            case 0x06: return "ROOT_THREAD_BLOCK";
            case 0x07: return "ROOT_MONITOR_USED";
            case 0x08: return "ROOT_THREAD_OBJ";
            case 100: return "CLASS";
            default: return "ROOT_" + t;
        }
    }

    static String holderName(int p, int[] order, int[] idom, int M) {
        int node = order[p];
        String n = keyName(cls[node]);
        int ip = idom[p];
        if (ip != M - 1) {
            String l = edgeLabel.get(((long) order[ip] << 32) | node);
            if (l != null) n += " (via " + l + ")";
        }
        return n;
    }

    static void printTree(StringBuilder sb, int k, int depth, ArrayList<ArrayList<Integer>> childC, Integer[] cand, int[] order, int[] parent,
                          long[] ret, int[] cnt, long[] excl, int[] idom, int M, long total, long printThr, HashMap<Integer, String> rootOf, int[] lines) {
        int p = cand[k];
        if (ret[p] < printThr || lines[0] > 400) return;
        lines[0]++;
        for (int i = 0; i < depth; i++) sb.append("  ");
        sb.append("C").append(k).append(" ").append(mib(ret[p])).append(" (").append(pct(ret[p], total)).append(") self+leaf ").append(mib(excl[k])).append(", ")
            .append(cnt[p]).append(" objs  ").append(holderName(p, order, idom, M));
        String ro = rootOf.get(order[p]);
        if (idom[p] == M - 1 && ro != null) sb.append("  [").append(ro).append("]");
        sb.append("\n");
        ArrayList<Integer> ch = new ArrayList<>(childC.get(k));
        ch.sort((x, y) -> Long.compare(ret[cand[y]], ret[cand[x]]));
        for (int c : ch) printTree(sb, c, depth + 1, childC, cand, order, parent, ret, cnt, excl, idom, M, total, printThr, rootOf, lines);
    }

    static String pathString(int[] path, HashMap<Integer, String> rootOf) {
        StringBuilder sb = new StringBuilder();
        int n = path.length;
        String ro = n > 0 ? rootOf.get(path[0]) : null;
        sb.append(ro == null ? "[root]" : "[" + ro + "]");
        for (int i = 0; i < n; i++) {
            if (n > 10 && i == 3) {
                sb.append(" ... (").append(n - 3 - 7).append(" hops) ");
                i = n - 8;
                continue;
            }
            String nm = keyName(cls[path[i]]);
            if (i == 0) sb.append(" ").append(nm);
            else {
                String l = edgeLabel.get(((long) path[i - 1] << 32) | path[i]);
                sb.append(" -> ").append(l == null ? "?" : l).append(" => ").append(nm);
            }
        }
        return sb.toString().replace("|", "\\|");
    }

    static int[] pathOf(int k, List<Integer> targets, List<int[]> paths) {
        int ti = targets.indexOf(k);
        return paths.get(ti);
    }

    static String holderRow(int rank, int k, Integer[] cand, int[] order, long[] ret, int[] cnt, int[] idom, int M, long total,
                            List<int[]> paths, List<Integer> targets, HashMap<Integer, String> rootOf, int[] candParent, int kk) {
        int p = cand[k];
        int node = order[p];
        String par = candParent[k] < 0 ? "(root)" : "C" + candParent[k];
        return "| C" + k + " | " + mib(ret[p]) + " | " + pct(ret[p], total) + " | " + cnt[p] + " | " + mib(size[node]) + " | " + keyName(cls[node]).replace("|", "\\|")
            + " | " + par + " | " + pathString(pathOf(k, targets, paths), rootOf) + " |\n";
    }

    static String holderRowExcl(int rank, int k, Integer[] cand, int[] order, long[] ret, int[] cnt, int[] idom, int M, long total,
                                List<int[]> paths, List<Integer> targets, HashMap<Integer, String> rootOf, int[] candParent, long[] excl) {
        int p = cand[k];
        int node = order[p];
        String par = candParent[k] < 0 ? "(root)" : "C" + candParent[k];
        return "| C" + k + " | " + mib(excl[k]) + " | " + pct(excl[k], total) + " | " + mib(ret[p]) + " | " + cnt[p] + " | " + keyName(cls[node]).replace("|", "\\|")
            + " | " + par + " | " + pathString(pathOf(k, targets, paths), rootOf) + " |\n";
    }
}
