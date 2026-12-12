package org.embeddedt.embeddium.render;

/**
 * A particle whose animated sprite must be reported each time it is drawn. Embium's render hook does it; a drawer that
 * replaces {@code render} (Sleepium's particle records) calls this instead.
 */
public interface SpriteTickingParticle {
    void embeddium$markSprite();
}
