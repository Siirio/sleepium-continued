package dev.lull.optsupport;

/** The z steps of a locate ring (StructureRingWalkMixin): vanilla walks the whole square and looks only at its edge. */
public final class RingWalk {
    private RingWalk() {}

    /** the z offset after dz: every one on the two x edges, else from -radius straight to radius (and then past it) */
    public static int next(int dz, int radius, boolean xEdge) {
        return xEdge || dz != -radius ? dz + 1 : radius;
    }
}
