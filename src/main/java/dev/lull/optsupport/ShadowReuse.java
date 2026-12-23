package dev.lull.optsupport;

/** After a burst of misses, use the original view-dependent shadow frustum until terrain settles. */
public final class ShadowReuse {
    private static final int MISS_LIMIT = 4;
    private static final int MAX_BYPASS = 12;
    private int misses, remaining, lastMesh;

    public boolean bypass(int mesh) {
        if (remaining == 0) return false;
        if (mesh == lastMesh) {
            remaining = 0;
            return false;
        }
        lastMesh = mesh;
        remaining--;
        return true;
    }

    public void record(boolean hit, int mesh) {
        if (hit) {
            misses = 0;
        } else if (++misses >= MISS_LIMIT) {
            lastMesh = mesh;
            remaining = MAX_BYPASS;
            misses = 0;
        }
    }

    public void reset() {
        remaining = misses = 0;
    }
}
