package dev.lull.merged.ferritecore;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.CubeVoxelShape;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.SliceShape;
import net.minecraft.world.phys.shapes.SubShape;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One instance for equal collision shapes and equal occlusion face shapes of block states. A duplicate also takes over
 * the kept shape's parts, so a mod's own shape cache that holds it shares them too. Adapted from FerriteCore's
 * BlockStateCacheImpl and shape hashes (MIT, Copyright (c) 2020 malte0811, see LICENSE beside this file); unlike them,
 * subclasses of the vanilla shape classes are never merged. The private fields are opened by accesstransformer.cfg.
 */
public final class ShapeDedup {
    private static final Hash.Strategy<VoxelShape> SAME = new Hash.Strategy<VoxelShape>() {
        @Override
        public int hashCode(VoxelShape shape) {
            return hash(shape);
        }

        @Override
        public boolean equals(VoxelShape a, VoxelShape b) {
            return a == b || a != null && b != null && same(a, b);
        }
    };
    private static final Object2ObjectOpenCustomHashMap<VoxelShape, VoxelShape> COLLISION = new Object2ObjectOpenCustomHashMap<>(SAME);
    /** by the shape the six faces were cut from */
    private static final Object2ObjectOpenCustomHashMap<VoxelShape, VoxelShape[]> OCCLUSION = new Object2ObjectOpenCustomHashMap<>(SAME);
    /** face arrays of nothing but the full block and the empty shape: at most 64 of them */
    private static final Object2ObjectOpenCustomHashMap<Object[], VoxelShape[]> PLAIN = new Object2ObjectOpenCustomHashMap<>(IdentityArrays.STRATEGY);
    private static volatile boolean used;

    static {
        // code compares with Shapes.empty() by identity: it is the one kept for shapes equal to it
        COLLISION.put(Shapes.empty(), Shapes.empty());
    }

    private ShapeDedup() {}

    /** the kept instance for this collision shape; only array shapes are merged, as in FerriteCore */
    public static synchronized VoxelShape collision(VoxelShape shape) {
        used = true;
        if (shape.getClass() != ArrayVoxelShape.class) return shape;
        VoxelShape kept = COLLISION.putIfAbsent(shape, shape);
        if (kept == null) return shape;
        share(kept, shape);
        return kept;
    }

    /** the kept instance if there is one, adding nothing; the shape itself while nothing was ever merged */
    public static VoxelShape known(VoxelShape shape) {
        if (!used) return shape;
        synchronized (ShapeDedup.class) {
            VoxelShape kept = COLLISION.get(shape);
            return kept == null ? shape : kept;
        }
    }

    /** the kept face array for a state's occlusion shapes (nobody writes it after it is filled) */
    public static synchronized VoxelShape[] occlusion(VoxelShape[] faces) {
        VoxelShape source = sliced(faces);
        if (source == null) return plain(faces);
        VoxelShape[] kept = OCCLUSION.putIfAbsent(source, faces);
        if (kept == null || !sameFaces(kept, faces)) return faces;
        share(sliced(kept), source);
        return kept;
    }

    private static VoxelShape[] plain(VoxelShape[] faces) {
        if (faces == null) return null;
        for (VoxelShape face : faces) if (face != Shapes.block() && face != Shapes.empty()) return faces;
        VoxelShape[] kept = PLAIN.putIfAbsent(faces, faces);
        return kept == null ? faces : kept;
    }

    /** the first sliced face only finds a candidate: every face must cut the same shape */
    private static boolean sameFaces(VoxelShape[] kept, VoxelShape[] faces) {
        if (kept.length != faces.length) return false;
        for (int i = 0; i < faces.length; i++) {
            VoxelShape a = kept[i];
            VoxelShape b = faces[i];
            if (a instanceof SliceShape x && b instanceof SliceShape y) {
                if (!same(x.delegate, y.delegate)) return false;
            } else if (!same(a, b)) return false;
        }
        return true;
    }

    private static VoxelShape sliced(VoxelShape[] faces) {
        if (faces != null)
            for (VoxelShape face : faces) if (face instanceof SliceShape slice) return slice.delegate;
        return null;
    }

    private static void share(VoxelShape kept, VoxelShape duplicate) {
        if (kept == duplicate || kept.getClass() != ArrayVoxelShape.class || duplicate.getClass() != ArrayVoxelShape.class) return;
        ArrayVoxelShape from = (ArrayVoxelShape) kept;
        ArrayVoxelShape to = (ArrayVoxelShape) duplicate;
        to.xs = from.xs;
        to.ys = from.ys;
        to.zs = from.zs;
        to.faces = from.faces;
        to.shape = from.shape;
    }

    /** same class and same content; a class not known here is only equal to itself */
    public static boolean same(VoxelShape a, VoxelShape b) {
        if (a == b) return true;
        Class<?> kind = a.getClass();
        if (kind != b.getClass()) return false;
        if (kind == ArrayVoxelShape.class) {
            ArrayVoxelShape x = (ArrayVoxelShape) a;
            ArrayVoxelShape y = (ArrayVoxelShape) b;
            return x.xs.equals(y.xs) && x.ys.equals(y.ys) && x.zs.equals(y.zs) && same(x.shape, y.shape);
        }
        if (kind == CubeVoxelShape.class) return same(a.shape, b.shape);
        if (kind == SliceShape.class) {
            SliceShape x = (SliceShape) a;
            SliceShape y = (SliceShape) b;
            return x.axis == y.axis && same(x.delegate, y.delegate) && same(x.shape, y.shape);
        }
        return false;
    }

    private static int hash(VoxelShape shape) {
        Class<?> kind = shape.getClass();
        if (kind == ArrayVoxelShape.class) {
            ArrayVoxelShape a = (ArrayVoxelShape) shape;
            return 31 * (31 * (31 * a.xs.hashCode() + a.ys.hashCode()) + a.zs.hashCode()) + hash(a.shape);
        }
        if (kind == CubeVoxelShape.class) return hash(shape.shape);
        if (kind == SliceShape.class) {
            SliceShape s = (SliceShape) shape;
            return 31 * (31 * s.axis.hashCode() + hash(s.shape)) + hash(s.delegate);
        }
        return System.identityHashCode(shape);
    }

    private static boolean same(DiscreteVoxelShape a, DiscreteVoxelShape b) {
        if (a == b) return true;
        if (a.getClass() != b.getClass() || a.getXSize() != b.getXSize() || a.getYSize() != b.getYSize()
                || a.getZSize() != b.getZSize()) return false;
        if (a.getClass() == BitSetDiscreteVoxelShape.class) {
            BitSetDiscreteVoxelShape x = (BitSetDiscreteVoxelShape) a;
            BitSetDiscreteVoxelShape y = (BitSetDiscreteVoxelShape) b;
            return x.xMin == y.xMin && x.yMin == y.yMin && x.zMin == y.zMin && x.xMax == y.xMax && x.yMax == y.yMax
                    && x.zMax == y.zMax && x.storage.equals(y.storage);
        }
        if (a.getClass() == SubShape.class) {
            SubShape x = (SubShape) a;
            SubShape y = (SubShape) b;
            return x.startX == y.startX && x.startY == y.startY && x.startZ == y.startZ && x.endX == y.endX
                    && x.endY == y.endY && x.endZ == y.endZ && same(x.parent, y.parent);
        }
        return false;
    }

    private static int hash(DiscreteVoxelShape shape) {
        int hash = 31 * (31 * shape.getXSize() + shape.getYSize()) + shape.getZSize();
        if (shape.getClass() == BitSetDiscreteVoxelShape.class) return 31 * hash + ((BitSetDiscreteVoxelShape) shape).storage.hashCode();
        if (shape.getClass() == SubShape.class) {
            SubShape s = (SubShape) shape;
            hash = 31 * (31 * (31 * hash + s.startX) + s.startY) + s.startZ;
            return 31 * hash + hash(s.parent);
        }
        return System.identityHashCode(shape);
    }
}
