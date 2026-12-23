package me.jellysquid.mods.sodium.client.render.chunk.occlusion;

import java.nio.ByteBuffer;

/** Embium's own Java section walk and its layout, reachable from the developer checks only (the package is closed). */
public final class GridWalkRef {
    public static final int CELL_BYTES = GridWalk.CELL_BYTES;
    public static final int VISIBILITY_AT = GridWalk.VISIBILITY_AT;
    public static final int X_AT = GridWalk.X_AT;
    public static final int Z_AT = GridWalk.Z_AT;
    public static final int STAMP_AT = GridWalk.STAMP_AT;
    public static final int INCOMING_AT = GridWalk.INCOMING_AT;
    public static final int ADJACENCY_AT = GridWalk.ADJACENCY_AT;
    public static final int START_AT = GridWalk.START_AT;
    public static final int STAMP_NUMBER_AT = GridWalk.STAMP_NUMBER_AT;
    public static final int FLAGS_AT = GridWalk.FLAGS_AT;
    public static final int BITS_AT = GridWalk.BITS_AT;
    public static final int MIN_Y_AT = GridWalk.MIN_Y_AT;
    public static final int ORIGIN_AT = GridWalk.ORIGIN_AT;
    public static final int CAMERA_INT_AT = GridWalk.CAMERA_INT_AT;
    public static final int CAMERA_FRAC_AT = GridWalk.CAMERA_FRAC_AT;
    public static final int DISTANCE_AT = GridWalk.DISTANCE_AT;
    public static final int CAMERA_AT = GridWalk.CAMERA_AT;
    public static final int PLANES_AT = GridWalk.PLANES_AT;
    public static final int FRAME_BYTES = GridWalk.FRAME_BYTES;
    public static final int BOXES_AT = GridWalk.BOXES_AT;
    public static final int PLANE_COUNT_AT = GridWalk.PLANE_COUNT_AT;
    public static final int REJECT_AT = GridWalk.REJECT_AT;
    public static final int ACCEPT_AT = GridWalk.ACCEPT_AT;
    public static final int SHAPE_PLANES_AT = GridWalk.SHAPE_PLANES_AT;
    public static final int SHAPE = GridWalk.SHAPE;

    private GridWalkRef() {}

    public static int walk(ByteBuffer frame, ByteBuffer cells, ByteBuffer queue) {
        return GridWalk.walk(frame, cells, queue);
    }
}
