package dev.lull.nat;

import java.nio.ByteBuffer;

/** A {@code NormalNoise} or {@code BlendedNoise} that carries its own program (the noise mixins). */
public interface ProgrammedNoise {
    ByteBuffer sleep$program();
}
