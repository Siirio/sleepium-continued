package dev.lull.nat;

import me.jellysquid.mods.sodium.client.render.viewport.frustum.CullShape;

public interface ShadowFrustum {
    boolean sleep$planes(CullShape out);
}
