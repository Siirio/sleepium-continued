package dev.lull.merged.compat.core;

/**
 * The decision for "this baked face lies on the block boundary plane it points out of, inside the block": no Minecraft
 * types, so tools/RenderFixRulesCheck can run the very same code over the models of the real jars.
 *
 * Coordinates are block units (0..1) of the four baked corners; facing is the quad's own direction (Direction
 * 3D data value: down 0, up 1, north 2, south 3, west 4, east 5). A face is on the plane when all four corners are
 * within {@link #EPS} of 0 or of 1 along one axis (the blockstate rotation leaves float errors of about 1e-7 there).
 */
public final class RenderFixRules {
    public static final float EPS = 1.0e-5f;

    /** result codes when the face is left alone (returned negated) */
    public static final int OFF_PLANE = 1, STICKS_OUT = 2, WRONG_FACING = 3, DEGENERATE = 4, BAD_QUAD = 5;

    private RenderFixRules() {
    }

    /** the Direction 3D data value to cull the face with (0..5), or the negated reason code */
    public static int classify(float[] x, float[] y, float[] z, int facing) {
        float[][] axes = {x, y, z};
        int axis = -1;
        boolean upper = false;
        for (int a = 0; a < 3; a++) {
            boolean low = true, high = true;
            for (int i = 0; i < 4; i++) {
                float c = axes[a][i];
                if (Math.abs(c) > EPS) low = false;
                if (Math.abs(c - 1.0f) > EPS) high = false;
            }
            if (low || high) {
                if (axis >= 0) return -DEGENERATE; // on two planes at once: a line or a point
                axis = a;
                upper = high;
            }
        }
        if (axis < 0) return -OFF_PLANE;
        for (int a = 0; a < 3; a++) {
            if (a == axis) continue;
            for (int i = 0; i < 4; i++) {
                if (axes[a][i] < -EPS || axes[a][i] > 1.0f + EPS) return -STICKS_OUT;
            }
        }
        int direction = axis == 1 ? (upper ? 1 : 0) : axis == 2 ? (upper ? 3 : 2) : (upper ? 5 : 4);
        if (facing != direction) return -WRONG_FACING;
        // the face has to have an area, or the facing above is only the default for a zero normal
        double ux = x[1] - x[0], uy = y[1] - y[0], uz = z[1] - z[0];
        double vx = x[2] - x[1], vy = y[2] - y[1], vz = z[2] - z[1];
        double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        if (nx * nx + ny * ny + nz * nz < 1.0e-14) return -DEGENERATE;
        return direction;
    }
}
